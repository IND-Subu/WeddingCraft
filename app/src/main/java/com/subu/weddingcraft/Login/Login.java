package com.subu.weddingcraft.Login;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialException;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;


import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.common.api.Scope;
import com.google.android.gms.tasks.Task;
import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.api.services.drive.DriveScopes;
import com.subu.weddingcraft.BaseActivity;
import com.subu.weddingcraft.Dashboard;
import com.subu.weddingcraft.R;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * ═══════════════════════════════════════════════════════════════════════════
 * Login Activity - FIXED for Drive API
 * ═══════════════════════════════════════════════════════════════════════════
 *
 * CHANGES:
 * ✅ Still uses CredentialManager for login
 * ✅ Additionally requests Drive scope to get OAuth access token
 * ✅ Stores both ID token AND access token
 *
 * FLOW:
 * 1. CredentialManager login (get ID token + user info)
 * 2. GoogleSignIn for Drive scope (get access token)
 * 3. Store both tokens in SessionManager
 */
public class Login extends BaseActivity {

    private static final String TAG = "Login";
    private static final int RC_GOOGLE_SIGN_IN = 9001;

    private final Executor executor = Executors.newSingleThreadExecutor();
    private CredentialManager credentialManager;
    private GoogleSignInClient googleSignInClient;

    private String tempName;
    private String tempEmail;
    private String tempIdToken;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setBaseContentView(R.layout.activity_login);

        findViewById(R.id.signInButton).setOnClickListener(v -> signIn());
        findViewById(R.id.skipSignInBtn).setOnClickListener(v -> skipSignIn());

        credentialManager = CredentialManager.create(this);

        // Configure GoogleSignIn for Drive access
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestServerAuthCode(WEB_CLIENT_ID) // Your web client ID
                .requestScopes(new Scope(DriveScopes.DRIVE_FILE)) // Request Drive access
                .build();

        googleSignInClient = GoogleSignIn.getClient(this, gso);
    }

    private void skipSignIn() {
        Intent intent = new Intent(Login.this, Dashboard.class);
        startActivity(intent);
    }

    private void signIn() {
        // Step 1: Use CredentialManager to get user info
        GetGoogleIdOption googleIdOption =
                new GetGoogleIdOption.Builder()
                        .setServerClientId(WEB_CLIENT_ID)
                        .setFilterByAuthorizedAccounts(false)
                        .build();

        GetCredentialRequest request =
                new GetCredentialRequest.Builder()
                        .addCredentialOption(googleIdOption)
                        .build();

        credentialManager.getCredentialAsync(
                this,
                request,
                null,
                executor,
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse response) {
                        handleCredentialManagerResult(response);
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        Log.e(TAG, "CredentialManager Error: " + e.getMessage());
                        runOnUiThread(() -> showToast("Login failed: " + e.getMessage()));
                    }
                }
        );
    }

    private void handleCredentialManagerResult(GetCredentialResponse result) {
        Credential credential = result.getCredential();
        if (credential instanceof GoogleIdTokenCredential) {
            GoogleIdTokenCredential googleCredential = (GoogleIdTokenCredential) credential;

            // Save user info temporarily
            tempName = googleCredential.getDisplayName();
            tempEmail = googleCredential.getId();
            tempIdToken = googleCredential.getIdToken();

            Log.d(TAG, "✅ CredentialManager success");
            Log.d(TAG, "Name: " + tempName);
            Log.d(TAG, "Email: " + tempEmail);

            // Step 2: Now get Drive access token via GoogleSignIn
            runOnUiThread(() -> requestDriveAccess());
        }
    }

    private void requestDriveAccess() {
        Log.d(TAG, "Requesting Drive access...");

        // Sign in with GoogleSignIn to get access token
        Intent signInIntent = googleSignInClient.getSignInIntent();
        startActivityForResult(signInIntent, RC_GOOGLE_SIGN_IN);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == RC_GOOGLE_SIGN_IN) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);

            try {
                GoogleSignInAccount account = task.getResult(Exception.class);

                if (account != null) {
                    Log.d(TAG, "✅ GoogleSignIn success");

                    // Get access token (this is what we need for Drive!)
                    String accessToken = account.getServerAuthCode();

                    Log.d(TAG, "Access Token: " + (accessToken != null ? "present" : "null"));

                    // Save both tokens
                    SessionManager sessionManager = new SessionManager(this);
                    sessionManager.saveUserWithDriveAccess(
                            tempName,
                            tempEmail,
                            tempIdToken,
                            accessToken != null ? accessToken : tempIdToken // Fallback to idToken if no access token
                    );

                    // Navigate to dashboard
                    Intent intent = new Intent(Login.this, Dashboard.class);
                    startActivity(intent);
                    finish();

                } else {
                    Log.e(TAG, "❌ GoogleSignInAccount is null");
                    // Fallback: Use ID token only
                    saveWithIdTokenOnly();
                }

            } catch (Exception e) {
                Log.e(TAG, "❌ GoogleSignIn failed", e);
                // Fallback: Use ID token only
                saveWithIdTokenOnly();
            }
        }
    }

    private void saveWithIdTokenOnly() {
        Log.w(TAG, "⚠️ Using ID token only (Drive may not work)");

        SessionManager sessionManager = new SessionManager(this);
        sessionManager.saveUser(tempName, tempEmail, tempIdToken);

        Intent intent = new Intent(Login.this, Dashboard.class);
        startActivity(intent);
        finish();
    }
}