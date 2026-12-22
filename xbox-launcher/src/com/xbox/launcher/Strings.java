package com.xbox.launcher;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

// The launcher's own labels and input presets, in the TV's language.
final class Strings {
    private static final String[] EN = {
        "Settings", "Add app", "Network", "Offline", "Sound", "Picture",
        "Move", "Replace", "Remove from home", "Uninstall", "App info",
        "Use arrows to move, then press OK", "All apps are already here", "Add an app", "Replace %s", "Wallpaper", "TV settings", "Brightness",
        "Rename", "Show hidden inputs", "TV", "PlayStation", "Xbox", "Switch", "Laptop", "PC", "Blu-ray", "Soundbar", "Type a name…",
        "Recent", "Games", "Apps", "Inputs", "Store",
    };

    private static final Map<String, String[]> LANGS = new HashMap<>();
    static {
        LANGS.put("es", new String[] {
            "Ajustes", "Añadir app", "Red", "Sin conexión", "Sonido", "Imagen",
            "Mover", "Reemplazar", "Quitar del inicio", "Desinstalar", "Info. de la app",
            "Usa las flechas para mover y pulsa OK", "Todas las apps ya están aquí", "Añadir una app", "Reemplazar %s", "Fondo de pantalla", "Ajustes de la TV", "Brillo",
            "Renombrar", "Mostrar entradas ocultas", "TV", "PlayStation", "Xbox", "Switch", "Portátil", "PC", "Blu-ray", "Barra de sonido", "Escribe un nombre…",
            "Recientes", "Juegos", "Apps", "Entradas", "Tienda",
        });
        LANGS.put("fr", new String[] {
            "Paramètres", "Ajouter une app", "Réseau", "Hors ligne", "Son", "Image",
            "Déplacer", "Remplacer", "Retirer de l'accueil", "Désinstaller", "Infos sur l'app",
            "Utilisez les flèches pour déplacer, puis appuyez sur OK", "Toutes les apps sont déjà là", "Ajouter une app", "Remplacer %s", "Fond d'écran", "Paramètres du téléviseur", "Luminosité",
            "Renommer", "Afficher les entrées masquées", "TV", "PlayStation", "Xbox", "Switch", "Ordinateur portable", "PC", "Blu-ray", "Barre de son", "Saisir un nom…",
            "Récents", "Jeux", "Apps", "Entrées", "Boutique",
        });
        LANGS.put("de", new String[] {
            "Einstellungen", "App hinzufügen", "Netzwerk", "Offline", "Ton", "Bild",
            "Verschieben", "Ersetzen", "Vom Startbildschirm entfernen", "Deinstallieren", "App-Info",
            "Mit Pfeiltasten verschieben, dann OK drücken", "Alle Apps sind schon da", "App hinzufügen", "%s ersetzen", "Hintergrund", "TV-Einstellungen", "Helligkeit",
            "Umbenennen", "Ausgeblendete Eingänge anzeigen", "TV", "PlayStation", "Xbox", "Switch", "Laptop", "PC", "Blu-ray", "Soundbar", "Namen eingeben…",
            "Zuletzt gespielt", "Spiele", "Apps", "Eingänge", "Store",
        });
        LANGS.put("it", new String[] {
            "Impostazioni", "Aggiungi app", "Rete", "Offline", "Audio", "Immagine",
            "Sposta", "Sostituisci", "Rimuovi dalla home", "Disinstalla", "Info app",
            "Usa le frecce per spostare, poi premi OK", "Tutte le app sono già qui", "Aggiungi un'app", "Sostituisci %s", "Sfondo", "Impostazioni TV", "Luminosità",
            "Rinomina", "Mostra ingressi nascosti", "TV", "PlayStation", "Xbox", "Switch", "Portatile", "PC", "Blu-ray", "Soundbar", "Digita un nome…",
            "Recenti", "Giochi", "App", "Ingressi", "Store",
        });
        LANGS.put("pt", new String[] {
            "Configurações", "Adicionar app", "Rede", "Sem conexão", "Som", "Imagem",
            "Mover", "Substituir", "Remover do início", "Desinstalar", "Informações do app",
            "Use as setas para mover e depois aperte OK", "Todos os apps já estão aqui", "Adicionar um app", "Substituir %s", "Plano de fundo", "Configurações da TV", "Brilho",
            "Renomear", "Mostrar entradas ocultas", "TV", "PlayStation", "Xbox", "Switch", "Notebook", "PC", "Blu-ray", "Barra de som", "Digite um nome…",
            "Recent", "Jogos", "Apps", "Entradas", "Loja",
        });
    }

    private Strings() {}

    static String lang() { return Locale.getDefault().getLanguage(); }

    static String t(String en) {
        Locale l = Locale.getDefault();
        String key = l.getLanguage() + "-" + l.getCountry();
        if ("zh".equals(l.getLanguage())) {
            if ("Hant".equals(l.getScript())) key = "zh-TW";
            else if ("Hans".equals(l.getScript())) key = "zh";
        }
        String[] table = LANGS.get(key);
        if (table == null) table = LANGS.get(l.getLanguage());
        if (table == null) return en;
        for (int i = 0; i < EN.length; i++)
            if (EN[i].equals(en)) return i < table.length ? table[i] : en;
        return en;
    }

    static String datePattern() {
        if ("en".equals(lang())) return "EEEE, d MMMM";
        return android.text.format.DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMM");
    }
}