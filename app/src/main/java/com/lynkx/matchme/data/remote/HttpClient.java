package com.lynkx.matchme.data.remote;

import android.util.Base64;

import com.lynkx.matchme.BuildConfig;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Client HTTP de base centralisant les communications réseau de l'application Lynkx.
 * Cette classe abstraite configure de manière générique les connexions réseau sécurisées,
 * gère l'authentification globale requise par l'infrastructure backend et implémente
 * une politique de résilience face aux pannes transitoires.
 *
 * @author LYNKX Development Team
 */
public class HttpClient {
    
    /**
     * URL de base pointant vers le répertoire des scripts PHP de l'API Lynkx.
     */
    public static final String BASE = "https://www.nicolas-denis.net/lynkx/Scripts/";

    /** Identifiant technique pour l'authentification de sécurité Basic. */
    private static final String BASIC_USER = BuildConfig.API_KEY;
    private static final String BASIC_PASS = BuildConfig.API_PASS;

    /**
     * Lit l'intégralité d'un flux d'entrée de données et le convertit en chaîne de caractères.
     * Utilise un tampon de lecture optimisé appliquant l'encodage standard UTF-8.
     *
     * @param is Le flux d'entrée (InputStream) à consommer.
     * @return La chaîne textuelle consolidée représentant le contenu du flux.
     * @throws Exception Si une anomalie survient durant le processus de lecture de l'I/O.
     */
    private static String readAll(InputStream is) throws Exception {
        BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        br.close();
        return sb.toString();
    }

    /**
     * Génère l'en-tête d'authentification HTTP normalisé requis pour franchir la passerelle API.
     * Assemble les identifiants système et applique un encodage Base64 sans retour à la ligne.
     *
     * @return Une chaîne formattée prête pour l'en-tête de protocole Authorization.
     */
    private static String basicAuthHeader() {
        String credentials = BASIC_USER + ":" + BASIC_PASS;
        String encoded = Base64.encodeToString(credentials.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
        return "Basic " + encoded;
    }

    /**
     * Transmet un objet JSON brut via une requête POST synchrone et retourne la réponse textuelle du serveur.
     * <p>
     * Bu méthode intègre un algorithme robuste de tolérance aux pannes : en cas d'erreur de classe 5xx 
     * (défaillance serveur) ou de coupure réseau spontanée, l'appel effectue automatiquement jusqu'à 
     * 3 tentatives successives rythmées par un délai de temporisation avant de propager l'exception.
     * </p>
     *
     * @param urlStr   L'adresse absolue du endpoint ou script ciblé.
     * @param jsonBody L'objet JSONObject contenant la charge utile (payload) à acheminer.
     * @return La réponse décodée du serveur (flux nominal ou flux d'erreur applicative).
     * @throws Exception Si le seuil maximal de tentatives est dépassé ou si l'accès réseau est impossible.
     */
    public static String postJson(String urlStr, JSONObject jsonBody) throws Exception {
        final int MAX_ATTEMPTS  = 3;
        final int CONNECT_MS    = 10_000;
        final int READ_MS       = 15_000;
        final int RETRY_DELAY   = 700;

        Exception lastEx = null;

        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {

            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(urlStr).openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setRequestProperty("Accept", "application/json");
                conn.setRequestProperty("Authorization", basicAuthHeader());
                conn.setConnectTimeout(CONNECT_MS);
                conn.setReadTimeout(READ_MS);
                conn.setDoOutput(true);

                byte[] payload = jsonBody.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(payload);
                }

                int code = conn.getResponseCode();

                if (code >= 500 && attempt < MAX_ATTEMPTS - 1) {
                    conn.disconnect();
                    Thread.sleep(RETRY_DELAY);
                    continue;
                }

                InputStream is;
                if (code >= 200 && code < 300) {
                    is = conn.getInputStream();
                } else {
                    is = conn.getErrorStream();
                    if (is == null) return "";
                }
                return readAll(is);

            } catch (Exception e) {
                lastEx = e;
                if (conn != null) conn.disconnect();
                if (attempt < MAX_ATTEMPTS - 1) Thread.sleep(RETRY_DELAY);
            }
        }

        throw lastEx != null ? lastEx : new Exception("Échec après " + MAX_ATTEMPTS + " tentatives");
    }
}