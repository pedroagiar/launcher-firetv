package br.launcher.firetv;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.widget.Toast;

import java.text.Collator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Acha os apps instalados e decide qual vai em cada um dos sete blocos. */
final class Apps {
    static final class App {
        final String nome;
        final ComponentName tela;
        final Drawable imagem;
        final Drawable icone;
        App(String nome, ComponentName tela, Drawable imagem, Drawable icone) {
            this.nome = nome; this.tela = tela; this.imagem = imagem; this.icone = icone;
        }
    }

    static final String[] NOMES = {"Netflix", "YouTube", "HBO", "Prime Video", "Disney+", "Apple TV", "Apple Music"};
    /** Como reconhecer cada app pelo nome que ele mostra no aparelho. */
    private static final String[] PADROES = {"^netflix.*", "^youtube$", "^(hbo.*|max)$", ".*prime video.*", "^disney.*",
            "^apple tv.*", "^apple music.*"};
    /** Nomes internos, para o caso de o nome visível vir diferente. */
    private static final String[][] PACOTES = {
        {"com.netflix.ninja"}, {"com.amazon.firetv.youtube", "com.google.android.youtube.tv"},
        {"com.wbd.stream", "com.hbo.hbonow"}, {"com.amazon.firebat", "com.amazon.avod"}, {"com.disney.disneyplus"},
        {"com.apple.atve.amazon.appletv", "com.apple.atve.androidtv.appletv"}, {"com.apple.android.music"},
    };

    static List<App> todos(Context c) {
        PackageManager pm = c.getPackageManager();
        Map<String, App> m = new LinkedHashMap<>();
        for (String cat : new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
            for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(cat), 0)) {
                String pacote = r.activityInfo.packageName;
                if (!m.containsKey(pacote) && !pacote.equals(c.getPackageName())) m.put(pacote, criar(pm, r));
            }
        }
        List<App> l = new ArrayList<>(m.values());
        Collator ordem = Collator.getInstance(Dados.BR);
        l.sort((a, b) -> ordem.compare(a.nome, b.nome));
        return l;
    }

    private static App criar(PackageManager pm, ResolveInfo r) {
        Drawable b = r.activityInfo.loadBanner(pm);
        if (b == null) b = r.activityInfo.applicationInfo.loadBanner(pm);
        return new App(r.loadLabel(pm).toString(), new ComponentName(r.activityInfo.packageName, r.activityInfo.name),
                b, r.loadIcon(pm));
    }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("apps", Context.MODE_PRIVATE); }

    static void escolher(Context c, int bloco, App a) {
        prefs(c).edit().putString("bloco" + bloco, a.tela.flattenToString()).apply();
    }

    /** Pode devolver null: o app não está instalado. */
    static App doBloco(Context c, int bloco, List<App> todos) {
        String escolhido = prefs(c).getString("bloco" + bloco, null);
        if (escolhido != null)
            for (App a : todos) if (a.tela.flattenToString().equals(escolhido)) return a;
        for (App a : todos) if (a.nome.trim().toLowerCase(Dados.BR).matches(PADROES[bloco])) return a;
        for (String p : PACOTES[bloco])
            for (App a : todos) if (a.tela.getPackageName().equals(p)) return a;
        PackageManager pm = c.getPackageManager();
        for (String p : PACOTES[bloco]) { // instalado, mas fora da lista de apps
            Intent i = pm.getLeanbackLaunchIntentForPackage(p);
            if (i == null) i = pm.getLaunchIntentForPackage(p);
            ResolveInfo r = i == null ? null : pm.resolveActivity(i, 0);
            if (r != null) return criar(pm, r);
        }
        return null;
    }

    static void abrir(Context c, App a) {
        try {
            c.startActivity(new Intent(Intent.ACTION_MAIN).setComponent(a.tela)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(c, "Não consegui abrir " + a.nome, Toast.LENGTH_LONG).show();
            Registro.add(c, "Falha ao abrir " + a.tela + ": " + e.getMessage());
        }
    }

    private Apps() { }
}
