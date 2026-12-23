package br.launcher.firetv.teste;

import android.text.Html;
import android.util.Xml;

import org.json.JSONArray;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Confere, de dentro do Fire Stick, se cada fonte de dados responde. */
final class Fontes {
    interface Leitor { String ler(byte[] dados) throws Exception; }

    static final class Fonte {
        final String nome, url;
        final Leitor leitor;
        Fonte(String nome, String url, Leitor leitor) { this.nome = nome; this.url = url; this.leitor = leitor; }

        String testar() {
            try {
                return nome + ": OK. " + leitor.ler(baixar(url));
            } catch (Exception e) {
                return nome + ": FALHOU. " + e.getMessage();
            }
        }
    }

    static final Fonte[] TODAS = {
        new Fonte("g1", "https://g1.globo.com/rss/g1/", Fontes::rss),
        new Fonte("Forbes", "https://forbes.com.br/feed/", Fontes::rss),
        new Fonte("Folha", "https://feeds.folha.uol.com.br/emcimadahora/rss091.xml", Fontes::rss),
        new Fonte("Folha pelo Google Notícias", "https://news.google.com/rss/search?q=site:folha.uol.com.br+when:1d&hl=pt-BR&gl=BR&ceid=BR:pt-419", Fontes::rss),
        new Fonte("Clima", "https://api.open-meteo.com/v1/forecast?latitude=-22.9068&longitude=-43.1729&current=temperature_2m&daily=temperature_2m_max&timezone=America%2FSao_Paulo", b -> {
            JSONObject j = json(b);
            return j.getJSONObject("current").getDouble("temperature_2m") + "° agora, "
                    + j.getJSONObject("daily").getJSONArray("time").length() + " dias de previsão";
        }),
        new Fonte("Moedas", "https://economia.awesomeapi.com.br/last/USD-BRL,EUR-BRL,BTC-BRL,ETH-BRL", b -> {
            JSONObject j = json(b);
            StringBuilder s = new StringBuilder();
            for (String m : new String[]{"USD", "EUR", "BTC", "ETH"}) {
                JSONObject o = j.optJSONObject(m + "BRL");
                s.append(m).append(' ').append(o == null ? "não veio" : o.getString("bid")).append("  ");
            }
            return s.toString();
        }),
        new Fonte("Selic", "https://api.bcb.gov.br/dados/serie/bcdata.sgs.432/dados/ultimos/1?formato=json", b -> {
            JSONObject o = new JSONArray(texto(b)).getJSONObject(0);
            return o.getString("valor") + "% em " + o.getString("data");
        }),
        new Fonte("Ibovespa", "https://brapi.dev/api/quote/%5EBVSP", b ->
            json(b).getJSONArray("results").getJSONObject(0).get("regularMarketPrice") + " pontos"),
    };

    private static String texto(byte[] b) { return new String(b, StandardCharsets.UTF_8); }
    private static JSONObject json(byte[] b) throws Exception { return new JSONObject(texto(b)); }

    private static byte[] baixar(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(15000);
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 9) LauncherFireTV/0.1");
        try {
            int codigo = c.getResponseCode();
            if (codigo != 200) throw new IOException("resposta " + codigo);
            ByteArrayOutputStream s = new ByteArrayOutputStream();
            try (InputStream in = c.getInputStream()) {
                byte[] b = new byte[16384];
                for (int n; (n = in.read(b)) > 0; ) {
                    s.write(b, 0, n);
                    if (s.size() > 6_000_000) throw new IOException("arquivo grande demais");
                }
            }
            return s.toByteArray();
        } finally {
            c.disconnect();
        }
    }

    private static String rss(byte[] dados) throws Exception {
        XmlPullParser x = Xml.newPullParser();
        x.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false);
        x.setInput(new ByteArrayInputStream(dados), null);
        int itens = 0, comLead = 0, comLink = 0;
        String titulo = "", data = "sem data";
        boolean dentro = false;
        for (int t = x.getEventType(); t != XmlPullParser.END_DOCUMENT; t = x.next()) {
            if (t == XmlPullParser.END_TAG && "item".equals(x.getName())) dentro = false;
            if (t != XmlPullParser.START_TAG) continue;
            String tag = x.getName();
            if ("item".equals(tag)) { itens++; dentro = true; continue; }
            if (!dentro) continue;
            switch (tag) {
                case "title": { String v = conteudo(x); if (itens == 1) titulo = v; break; }
                case "description": if (conteudo(x).length() > 20) comLead++; break;
                case "link": if (conteudo(x).startsWith("http")) comLink++; break;
                case "pubDate": { String v = conteudo(x); if (itens == 1) data = v; break; }
                default: break;
            }
        }
        if (itens == 0) throw new IOException("nenhuma notícia no feed");
        return itens + " notícias, " + comLead + " com lead, " + comLink + " com link. Mais nova: \""
                + titulo + "\" (" + data + ")";
    }

    private static String conteudo(XmlPullParser x) throws Exception {
        return Html.fromHtml(x.nextText(), Html.FROM_HTML_MODE_COMPACT).toString().replace('\uFFFC', ' ').trim();
    }

    private Fontes() { }
}
