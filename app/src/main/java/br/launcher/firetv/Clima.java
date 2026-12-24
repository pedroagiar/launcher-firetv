package br.launcher.firetv;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Transforma a previsão bruta no que a tela mostra. */
final class Clima {
    static final class Hora { String rotulo, temp; int icone; }
    static final class Dia { String nome, chuva, min, max; int icone; }

    final String agora, curto, resumo, min, max, chuva;
    final int icone;
    final List<Hora> horas = new ArrayList<>();
    final List<Dia> dias = new ArrayList<>();

    Clima(JSONObject j, Date hoje) throws JSONException {
        JSONObject h = j.getJSONObject("hourly"), d = j.getJSONObject("daily"), a = j.getJSONObject("current");
        JSONArray ht = h.getJSONArray("time"), dt = d.getJSONArray("time");
        String horaAtual = new SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US).format(hoje);
        String diaAtual = horaAtual.substring(0, 10);
        int i0 = indice(ht, horaAtual), d0 = indice(dt, diaAtual);

        // O "agora" guardado envelhece; se passou muito tempo, vale a previsão da hora.
        boolean fresco = a.getString("time").startsWith(horaAtual);
        double t = fresco ? a.getDouble("temperature_2m") : h.getJSONArray("temperature_2m").getDouble(i0);
        int cod = fresco ? a.getInt("weather_code") : h.getJSONArray("weather_code").getInt(i0);
        agora = grau(t);
        icone = icone(cod, h.getJSONArray("is_day").getInt(i0) == 1);

        double soma = 0;
        for (int k = 0; k < 5; k++) {
            int i = i0 + k;
            Hora x = new Hora();
            x.rotulo = k == 0 ? "Agora" : Integer.parseInt(ht.getString(i).substring(11, 13)) + "h";
            x.temp = k == 0 ? agora : grau(h.getJSONArray("temperature_2m").getDouble(i));
            x.icone = k == 0 ? icone : icone(h.getJSONArray("weather_code").getInt(i), h.getJSONArray("is_day").getInt(i) == 1);
            soma += h.getJSONArray("temperature_2m").getDouble(i);
            horas.add(x);
        }

        boolean chove = cod >= 51;
        int vem = -1, para = -1;
        for (int k = 1; k <= 18 && i0 + k < ht.length(); k++) {
            boolean c = chuvaNaHora(h, i0 + k);
            if (!chove && c && vem < 0) vem = k;
            if (chove && !c && para < 0) para = k;
        }
        if (chove) {
            curto = para > 0 ? "Chuva até as " + rotulo(ht, i0 + para) : "Chuva pelas próximas horas";
        } else {
            curto = vem > 0 ? "Chuva a partir " + quando(ht, i0 + vem, diaAtual) : "Sem chuva à vista";
        }

        double mx = d.getJSONArray("temperature_2m_max").getDouble(d0), mn = d.getJSONArray("temperature_2m_min").getDouble(d0);
        max = grau(mx);
        min = grau(mn);
        chuva = porcento(d.getJSONArray("precipitation_probability_max"), d0);
        int hora = Integer.parseInt(horaAtual.substring(11));
        String calor = hora < 15 ? "Máxima de " + max + " hoje." : "Próximas horas perto de " + grau(soma / 5) + ".";
        String agua = chove ? (para > 0 ? " A chuva deve parar às " + rotulo(ht, i0 + para) + "." : " A chuva deve continuar.")
                : vem > 0 ? " A chuva deve chegar " + quando(ht, i0 + vem, diaAtual).replaceFirst("^das", "às").replaceFirst("^da", "à") + "." : " Sem chuva à vista.";
        resumo = calor + agua;

        SimpleDateFormat ler = new SimpleDateFormat("yyyy-MM-dd", Locale.US), nome = new SimpleDateFormat("EEEE", Dados.BR);
        for (int i = d0 + 1; i < dt.length() && dias.size() < 7; i++) {
            Dia x = new Dia();
            try {
                x.nome = maiuscula(nome.format(ler.parse(dt.getString(i))).replace("-feira", ""));
            } catch (java.text.ParseException e) {
                throw new JSONException("data inválida");
            }
            x.icone = icone(d.getJSONArray("weather_code").getInt(i), true);
            x.chuva = porcento(d.getJSONArray("precipitation_probability_max"), i);
            x.min = grau(d.getJSONArray("temperature_2m_min").getDouble(i));
            x.max = grau(d.getJSONArray("temperature_2m_max").getDouble(i));
            dias.add(x);
        }
    }

    private static int indice(JSONArray a, String inicio) throws JSONException {
        for (int i = 0; i < a.length(); i++) if (a.getString(i).startsWith(inicio)) return i;
        throw new JSONException("previsão vencida");
    }

    private static boolean chuvaNaHora(JSONObject h, int i) throws JSONException {
        return h.getJSONArray("weather_code").getInt(i) >= 51 && h.getJSONArray("precipitation_probability").optInt(i, 0) >= 40;
    }

    private static String rotulo(JSONArray ht, int i) throws JSONException {
        return Integer.parseInt(ht.getString(i).substring(11, 13)) + "h";
    }

    /** "das 22h" ou "das 3h de amanhã". */
    private static String quando(JSONArray ht, int i, String hoje) throws JSONException {
        String r = rotulo(ht, i);
        String art = r.equals("0h") ? "da meia-noite" : r.equals("1h") ? "da 1h" : "das " + r;
        return art + (ht.getString(i).startsWith(hoje) || r.equals("0h") ? "" : " de amanhã");
    }

    private static String porcento(JSONArray a, int i) { return a.isNull(i) ? "" : a.optInt(i) + "%"; }

    static String maiuscula(String s) { return s.substring(0, 1).toUpperCase(Dados.BR) + s.substring(1); }

    private static String grau(double t) { return Math.round(t) + "°"; }

    private static int icone(int codigo, boolean dia) {
        if (codigo >= 51) return R.drawable.ic_chuva;
        if (codigo >= 2) return R.drawable.ic_nuvem;
        return dia ? R.drawable.ic_sol : R.drawable.ic_lua;
    }
}
