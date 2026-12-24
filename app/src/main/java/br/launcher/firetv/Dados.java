package br.launcher.firetv;

import android.content.Context;
import android.text.Html;
import android.util.Xml;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.NumberFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.regex.Pattern;

/**
 * Busca notícias, clima e economia. Cada fonte falha sozinha: quando uma não
 * responde, continua valendo o último dado bom, guardado em arquivo.
 */
final class Dados {
    static final Locale BR = new Locale("pt", "BR");
    static final String[] TEMAS = {"Economia", "Política", "Rio"};
    private static final String FOLHA = "https://feeds.folha.uol.com.br/emcimadahora/rss091.xml";
    /** Para cada tema: veículo, endereço e trecho que o link precisa ter. */
    private static final String[][][] FEEDS = {
        {
            {"Forbes", "https://forbes.com.br/feed/", "/(forbes-money|negocios|economia|forbes-collab)/"},
            {"Folha", FOLHA, "/mercado/"},
            {"g1", "https://g1.globo.com/rss/g1/economia/", ""},
        },
        {
            {"Folha", FOLHA, "/poder/"},
            {"g1", "https://g1.globo.com/rss/g1/politica/", ""},
        },
        {
            {"g1", "https://g1.globo.com/rss/g1/rj/rio-de-janeiro/", ""},
            {"g1", "https://g1.globo.com/rss/g1/", "g1.globo.com/rj/rio-de-janeiro/"},
        },
    };
    /** Coletâneas de telejornal, galerias e transmissões. */
    private static final Pattern NAO_E_NOTICIA = Pattern.compile("^(V[ÍI]DEOS?|FOTOS?|AO VIVO|PODCAST|ASSISTA)\\b\\s*[:;|-]");
    private static final long DIA = 24 * 3600_000L;
    // Rio de Janeiro
    private static final String CLIMA = "https://api.open-meteo.com/v1/forecast?latitude=-22.9068&longitude=-43.1729"
            + "&current=temperature_2m,weather_code,is_day"
            + "&hourly=temperature_2m,weather_code,precipitation_probability,is_day"
            + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max"
            + "&timezone=America%2FSao_Paulo&forecast_days=8";

    private final Context c;
    /** Tudo o que a tela mostra: noticia_g1, clima, dolar, bitcoin... */
    private JSONObject tudo = new JSONObject();

    Dados(Context c) {
        this.c = c;
        try {
            tudo = new JSONObject(new String(Files.readAllBytes(arquivo().toPath()), StandardCharsets.UTF_8));
        } catch (IOException | JSONException primeiraVez) { /* começa vazio */ }
    }

    private File arquivo() { return new File(c.getFilesDir(), "dados.json"); }

    synchronized JSONObject ler(String chave) { return tudo.optJSONObject(chave); }

    JSONObject noticia(int tema) { return ler("tema_" + tema); }

    private interface Busca { void ir() throws Exception; }

    /** Roda fora da linha principal. */
    void atualizar() {
        noticias();
        tentar("clima", () -> guardar("clima", json(baixar(CLIMA, null))));
        tentar("moedas", this::moedas);
        tentar("selic", this::selic);
        tentar("ibovespa", this::ibovespa);
        synchronized (this) {
            try {
                Files.write(arquivo().toPath(), tudo.toString().getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                Registro.add(c, "Não guardei os dados: " + e.getMessage());
            }
        }
    }

    /** Pega a mais nova de cada veículo e reveza entre eles a cada atualização. */
    private void noticias() {
        Map<String, byte[]> baixados = new HashMap<>();
        long vez = System.currentTimeMillis() / 600_000;
        for (int t = 0; t < FEEDS.length; t++) {
            int tema = t;
            List<JSONObject> achadas = new ArrayList<>();
            for (String[] f : FEEDS[t]) {
                tentar(TEMAS[t] + ", " + f[0], () -> {
                    if (!baixados.containsKey(f[1])) baixados.put(f[1], baixar(f[1], null));
                    JSONObject n = maisNova(f[0], f[2], baixados.get(f[1])).put("tema", TEMAS[tema]);
                    // Feed abandonado: responde, mas parou no tempo.
                    if (System.currentTimeMillis() - n.optLong("quando") > 7 * DIA) throw new IOException("feed parado");
                    // Dois endereços do mesmo veículo contam como um: fica a mais nova.
                    for (JSONObject o : achadas)
                        if (o.optString("veiculo").equals(f[0])) {
                            if (o.optLong("quando") >= n.optLong("quando")) return;
                            achadas.remove(o);
                            break;
                        }
                    achadas.add(n);
                });
            }
            if (achadas.isEmpty()) continue;
            JSONObject escolhida = null;
            for (int k = 0; k < achadas.size() && escolhida == null; k++) {
                JSONObject n = achadas.get((int) ((vez + k) % achadas.size()));
                if (System.currentTimeMillis() - n.optLong("quando") < DIA) escolhida = n;
            }
            if (escolhida == null) // todas de ontem ou antes: fica a menos velha
                escolhida = Collections.max(achadas, Comparator.comparingLong(n -> n.optLong("quando")));
            JSONObject e = escolhida;
            tentar(TEMAS[t] + " escolhida: " + e.optString("veiculo"), () -> guardar("tema_" + tema, e));
        }
    }

    private boolean tentar(String nome, Busca b) {
        try {
            b.ir();
            Registro.add(c, "Dados " + nome + ": OK");
            return true;
        } catch (Exception e) {
            Registro.add(c, "Dados " + nome + ": FALHOU. " + e.getMessage());
            return false;
        }
    }

    private synchronized void guardar(String chave, JSONObject o) throws JSONException { tudo.put(chave, o); }

    // ---------- economia

    private void moedas() throws Exception {
        String[][] nomes = {{"dolar", "USD"}, {"euro", "EUR"}, {"bitcoin", "BTC"}, {"ethereum", "ETH"}};
        try {
            JSONObject j = json(baixar("https://economia.awesomeapi.com.br/last/USD-BRL,EUR-BRL,BTC-BRL,ETH-BRL", null));
            for (String[] n : nomes) {
                JSONObject o = j.getJSONObject(n[1] + "BRL");
                valor(n[0], o.getDouble("bid"), o.getDouble("pctChange"));
            }
        } catch (Exception e) {
            // Reserva: Banco Central para dólar e euro, Mercado Bitcoin para as criptos.
            Registro.add(c, "AwesomeAPI: " + e.getMessage() + ". Usando a reserva.");
            tentar("dólar pelo BC", () -> doBancoCentral("dolar", 1));
            tentar("euro pelo BC", () -> doBancoCentral("euro", 21619));
            JSONArray a = new JSONArray(texto(baixar("https://api.mercadobitcoin.net/api/v4/tickers?symbols=BTC-BRL,ETH-BRL", null)));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                double agora = o.getDouble("last"), antes = o.getDouble("open");
                valor(o.getString("pair").startsWith("BTC") ? "bitcoin" : "ethereum", agora, 100 * (agora / antes - 1));
            }
        }
    }

    private void doBancoCentral(String chave, int serie) throws Exception {
        JSONArray a = new JSONArray(texto(baixar("https://api.bcb.gov.br/dados/serie/bcdata.sgs." + serie
                + "/dados/ultimos/2?formato=json", null)));
        double antes = a.getJSONObject(0).getDouble("valor"), agora = a.getJSONObject(1).getDouble("valor");
        valor(chave, agora, 100 * (agora / antes - 1));
    }

    private void selic() throws Exception {
        JSONArray a = new JSONArray(texto(baixar(
                "https://api.bcb.gov.br/dados/serie/bcdata.sgs.432/dados/ultimos/1?formato=json", null)));
        guardar("selic", new JSONObject().put("valor", a.getJSONObject(0).getDouble("valor")));
    }

    private void ibovespa() throws Exception {
        File f = new File(c.getFilesDir(), "brapi.txt");
        if (!f.exists()) throw new IOException("falta a chave da brapi");
        String chave = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).trim();
        JSONObject o = json(baixar("https://brapi.dev/api/quote/%5EBVSP", chave)).getJSONArray("results").getJSONObject(0);
        valor("ibovespa", o.getDouble("regularMarketPrice"), o.getDouble("regularMarketChangePercent"));
    }

    private void valor(String chave, double v, double pct) throws JSONException {
        guardar(chave, new JSONObject().put("valor", v).put("pct", pct));
    }

    /** Android antigo ainda adianta o relógio no "horário de verão", que acabou em 2019. */
    static void acertarFuso() {
        if (TimeZone.getDefault().getID().equals("America/Sao_Paulo"))
            TimeZone.setDefault(TimeZone.getTimeZone("GMT-03:00"));
    }

    static String numero(double v, int casas) {
        NumberFormat n = NumberFormat.getInstance(BR);
        n.setMinimumFractionDigits(casas);
        n.setMaximumFractionDigits(casas);
        return n.format(v);
    }

    // ---------- notícias

    private static JSONObject maisNova(String veiculo, String trecho, byte[] dados) throws Exception {
        Pattern filtro = Pattern.compile(trecho);
        XmlPullParser x = Xml.newPullParser();
        x.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false);
        x.setInput(new ByteArrayInputStream(dados), null);
        String titulo = "", desc = "", sub = "", link = "", melhorTitulo = null, melhorLead = "", melhorLink = "";
        long quando = 0, melhor = -1;
        boolean dentro = false;
        for (int t = x.getEventType(); t != XmlPullParser.END_DOCUMENT; t = x.next()) {
            if (t == XmlPullParser.END_TAG && "item".equals(x.getName())) {
                dentro = false;
                boolean valida = !titulo.isEmpty() && link.startsWith("https://")
                        && !NAO_E_NOTICIA.matcher(titulo).find()
                        && (trecho.isEmpty() || filtro.matcher(link).find());
                if (valida && quando > melhor && quando <= System.currentTimeMillis() + 3600_000) {
                    melhor = quando;
                    melhorTitulo = titulo;
                    melhorLead = lead(sub.isEmpty() ? desc : sub, titulo);
                    melhorLink = link;
                }
            }
            if (t != XmlPullParser.START_TAG) continue;
            String tag = x.getName();
            if ("item".equals(tag)) {
                dentro = true;
                titulo = desc = sub = link = "";
                quando = 0;
                continue;
            }
            if (!dentro) continue;
            switch (tag) {
                case "title": titulo = limpar(x.nextText()); break;
                case "description": desc = limpar(x.nextText()); break;
                case "atom:subtitle": sub = limpar(x.nextText()); break;
                case "link": link = seguro(x.nextText().trim()); break;
                case "pubDate": quando = data(x.nextText().trim()); break;
                default: break;
            }
        }
        if (melhorTitulo == null) throw new IOException("nenhuma notícia desse tema");
        return new JSONObject().put("veiculo", veiculo).put("titulo", melhorTitulo).put("lead", melhorLead)
                .put("link", melhorLink).put("quando", melhor);
    }

    private static String seguro(String link) {
        int fim = link.lastIndexOf("*http"); // a Folha embrulha o link num redirecionador
        if (fim > 0) link = link.substring(fim + 1);
        return link.startsWith("http://") ? "https://" + link.substring(7) : link;
    }

    private static String limpar(String html) {
        return Html.fromHtml(html, Html.FROM_HTML_MODE_COMPACT).toString()
                .replace('\uFFFC', ' ').replace('\u00A0', ' ').replaceAll("\\s+", " ").trim();
    }

    /** Fica só com o começo do resumo, cortado em fim de frase ou de palavra. */
    static String lead(String s, String titulo) {
        s = s.replaceAll("(?i)\\s*(O post .* apareceu primeiro em .*|The post .* appeared first on .*|Leia mais \\(.*)$", "").trim();
        s = s.replaceFirst("^Forbes, a mais conceituada revista de negócios e economia do mundo\\.?\\s*", "");
        if (s.startsWith(titulo)) s = s.substring(titulo.length()).trim();
        if (s.length() <= 280) return s;
        String corte = s.substring(0, 280);
        int ponto = Math.max(corte.lastIndexOf(". "), corte.lastIndexOf("? "));
        if (ponto > 110) return corte.substring(0, ponto + 1);
        return corte.substring(0, Math.max(1, corte.lastIndexOf(' '))).replaceAll("[,;:\\s]+$", "") + "…";
    }

    private static long data(String s) {
        for (String f : new String[]{"EEE, d MMM yyyy HH:mm:ss Z", "d MMM yyyy HH:mm:ss Z", "EEE, d MMM yyyy HH:mm:ss zzz"}) {
            try {
                return new SimpleDateFormat(f, Locale.US).parse(s).getTime();
            } catch (ParseException outroFormato) { /* tenta o próximo */ }
        }
        return 0;
    }

    static String fonte(JSONObject n) {
        long min = Math.max(0, (System.currentTimeMillis() - n.optLong("quando")) / 60000);
        String ha = min < 1 ? "agora" : min < 60 ? "há " + min + " min" : min < 1440 ? "há " + min / 60 + " h"
                : "em " + new SimpleDateFormat("d/MM", BR).format(new Date(n.optLong("quando")));
        return "Fonte: " + n.optString("veiculo") + ", " + ha;
    }

    // ---------- rede

    private static String texto(byte[] b) { return new String(b, StandardCharsets.UTF_8); }
    private static JSONObject json(byte[] b) throws JSONException { return new JSONObject(texto(b)); }

    private static byte[] baixar(String url, String chave) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(10000);
        h.setReadTimeout(15000);
        h.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 9) LauncherFireTV/0.3");
        if (chave != null) h.setRequestProperty("Authorization", "Bearer " + chave);
        try {
            int codigo = h.getResponseCode();
            if (codigo != 200) throw new IOException("resposta " + codigo);
            ByteArrayOutputStream s = new ByteArrayOutputStream();
            try (InputStream in = h.getInputStream()) {
                byte[] b = new byte[16384];
                for (int n; (n = in.read(b)) > 0; ) {
                    s.write(b, 0, n);
                    if (s.size() > 6_000_000) throw new IOException("arquivo grande demais");
                }
            }
            return s.toByteArray();
        } finally {
            h.disconnect();
        }
    }
}
