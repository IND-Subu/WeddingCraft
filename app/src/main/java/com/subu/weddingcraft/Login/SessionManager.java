package com.subu.weddingcraft.Login;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * ═══════════════════════════════════════════════════════════════════════════
 * SessionManager - UPDATED for Drive API
 * ═══════════════════════════════════════════════════════════════════════════
 * <p>
 * CHANGES:
 * ✅ Added accessToken storage for Drive API
 * ✅ Maintains backward compatibility with existing code
 * <p>
 * STORAGE:
 * - name: Display name
 * - email: Email address
 * - idToken: ID token from CredentialManager
 * - accessToken: OAuth access token for Drive API (NEW!)
 */
public class SessionManager {

    private static final String PREF_NAME = "user_prefs";
    private static final String KEY_NAME = "name";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_ID_TOKEN = "idToken";
    private static final String KEY_ACCESS_TOKEN = "accessToken"; // NEW!

    private final SharedPreferences prefs;
    private final SharedPreferences.Editor editor;

    public SessionManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = prefs.edit();
    }

    /**
     * Save user (original method - still works)
     */
    public void saveUser(String name, String email, String idToken) {
        editor.putString(KEY_NAME, name);
        editor.putString(KEY_EMAIL, email);
        editor.putString(KEY_ID_TOKEN, idToken);
        editor.putString(KEY_ACCESS_TOKEN, idToken); // Use idToken as fallback
        editor.apply();
    }

    /**
     * Save user with Drive access (NEW!)
     */
    public void saveUserWithDriveAccess(String name, String email, String idToken, String accessToken) {
        editor.putString(KEY_NAME, name);
        editor.putString(KEY_EMAIL, email);
        editor.putString(KEY_ID_TOKEN, idToken);
        editor.putString(KEY_ACCESS_TOKEN, accessToken); // Separate access token for Drive
        editor.apply();
    }

    /**
     * Get user name
     */
    public String getName() {
        return prefs.getString(KEY_NAME, null);
    }

    /**
     * Get user email
     */
    public String getEmail() {
        return prefs.getString(KEY_EMAIL, null);
    }

    /**
     * Get ID token
     */
    public String getIdToken() {
        return prefs.getString(KEY_ID_TOKEN, null);
    }

    /**
     * Get access token for Drive (NEW!)
     */
    public String getAccessToken() {
        return prefs.getString(KEY_ACCESS_TOKEN, null);
    }

    /**
     * Check if user is logged in
     */
    public boolean isLoggedIn() {
        return prefs.getString(KEY_EMAIL, null) != null;
    }

    /**
     * Check if Drive access is available
     */
    public boolean hasDriveAccess() {
        String accessToken = prefs.getString(KEY_ACCESS_TOKEN, null);
        return accessToken != null && !accessToken.isEmpty();
    }

    /**
     * Clear session (logout)
     */
    public void logout() {
        editor.clear();
        editor.apply();
    }
}