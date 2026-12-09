package com.subu.weddingcraft.Helper;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupWindow;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.subu.weddingcraft.CardCatalog;
import com.subu.weddingcraft.R;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.RandomAccessFile;
import java.util.List;

public class WedCardHelper {
    private static final String TAG = "WedCardHelper";
    private final Context context;
    private final List<CardCatalog> cardList;
    private final OnWedCardChangedListener listener;

    public WedCardHelper(Context context, List<CardCatalog> cardList, OnWedCardChangedListener listener) {
        this.context = context;
        this.cardList = cardList;
        this.listener = listener;
    }

    public WedCardHelper(Context context){
        this.context = context;
        this.cardList = null;
        this.listener = null;
    }

    // Helper class to show context menu on long click App-wide
    public void showPopup(View view, int position) {
        @SuppressLint("InflateParams") View popupView = LayoutInflater.from(view.getContext()).inflate(R.layout.mycards_context_menu_layout, null);

        PopupWindow popup = new PopupWindow(
                popupView,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                true);

        popup.setElevation(8f);
        popup.setOutsideTouchable(true);
        popup.setFocusable(true);

        popupView.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        int popupWidth = popupView.getMeasuredWidth();
        int popupHeight = popupView.getMeasuredHeight();

        int[] location = new int[2];
        view.getLocationOnScreen(location);

        int xOffset = (view.getWidth() / 2) - (popupWidth / 2);
        int yOffset = -popupHeight - 20;

        popupView.findViewById(R.id.btn_edit).setOnClickListener(v -> {
            Toast.makeText(view.getContext(), "Edit", Toast.LENGTH_SHORT).show();
            popup.dismiss();
            // TODO: onEdit(position);
        });
        popupView.findViewById(R.id.btn_share).setOnClickListener(v -> {
            popup.dismiss();
            onShare(context, position);
        });
        popupView.findViewById(R.id.btn_delete).setOnClickListener(v -> {
            popup.dismiss();
            new AlertDialog.Builder(view.getContext()).setTitle("Delete Draft")
                    .setMessage("Are you sure you want to delete this draft?")
                    .setPositiveButton("Delete", (dialog, which) -> onDelete(position))
                    .setNegativeButton("Cancel", null).show();
        });

        popup.showAsDropDown(view, xOffset, yOffset);
    }

    private void onShare(Context context, int pos) {
        assert cardList != null;
        CardCatalog shareCard = cardList.get(pos);
        File file = shareCard.getWedCardFile().getAbsoluteFile();

        if (!file.exists()) {
            Toast.makeText(context, "File not found", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(
                    context, context.getPackageName() + ".provider", file
            );
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            context.startActivity(intent);
        } catch (Exception e) {
            Log.e(TAG, "Error sharing file", e);
            Toast.makeText(context, "Unable to share file", Toast.LENGTH_SHORT).show();
        }
    }

    private void onDelete(int pos) {
        assert cardList != null;
        CardCatalog deletingCard = cardList.get(pos);
        File cachedFile = deletingCard.getWedCardFile().getAbsoluteFile();
        Log.d(TAG, "Cached File to be delete: " + cachedFile);
        if (cachedFile.exists()) {
            if (cachedFile.delete()) Log.e(TAG, "Cached File deleted: " + cachedFile);
        }
        Uri deleteSAFFile = deletingCard.getSafUri();
        Log.d(TAG, "SAF Uri for the file: " + deleteSAFFile);
        try {
            DocumentsContract.deleteDocument(context.getContentResolver(), deleteSAFFile);
            if (listener != null) listener.onWedCardDelete(pos);
            else Log.e(TAG, "Listener is empty: " + null);
        } catch (Exception e) {
            Log.e("MyCards", "Failed to delete SAF file", e);
            Toast.makeText(context, "Failed to delete", Toast.LENGTH_SHORT).show();
        }
    }

    public String retrieveFileName(Uri uri) {
        try (InputStream in = context.getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(in))) {

            String version = reader.readLine();
            if (!"WEDCARD_V1".equals(version)) return null;

            String nameLine = reader.readLine();
            if (nameLine != null && nameLine.startsWith("name:")) {
                return nameLine.substring(5).trim();
            }

        } catch (Exception ignored) {
        }
        return null;
    }

    public static String readHashFromFile(File file) {

        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {

            byte[] magic = new byte[4];
            raf.readFully(magic);

            String magicStr = new String(magic);
            Log.d("IMPORT", "Magic from file: " + magicStr);

            if (!"WCD1".equals(magicStr)) return null;

            raf.readByte(); // version

            int metaLength = raf.readInt();
            Log.d("IMPORT", "Metadata length: " + metaLength);

            byte[] metaBytes = new byte[metaLength];
            raf.readFully(metaBytes);

            String metaJson = new String(metaBytes);
            Log.d("IMPORT", "Existing file metadata: " + metaJson);

            JSONObject obj = new JSONObject(metaJson);

            String hash = obj.optString("hash", null);

            Log.d("IMPORT", "Existing file hash: " + hash);

            return hash;

        } catch (Exception e) {
            Log.e("IMPORT", "Failed reading hash from file", e);
        }

        return null;
    }

    public static String readHashFromUri(Context ctx, Uri uri) {

        try (
                InputStream in = ctx.getContentResolver().openInputStream(uri);
                DataInputStream dis = new DataInputStream(in)
        ) {

            byte[] magic = new byte[4];
            dis.readFully(magic);

            String magicStr = new String(magic);
            Log.d("IMPORT", "Magic from URI: " + magicStr);

            if (!"WCD1".equals(magicStr)) {
                Log.w("IMPORT", "Invalid magic header");
                return null;
            }

            dis.readByte(); // version

            int metaLength = dis.readInt();
            Log.d("IMPORT", "Metadata length: " + metaLength);

            byte[] metaBytes = new byte[metaLength];
            dis.readFully(metaBytes);

            String metaJson = new String(metaBytes);
            Log.d("IMPORT", "Metadata JSON: " + metaJson);

            JSONObject obj = new JSONObject(metaJson);

            String hash = obj.optString("hash", null);

            Log.d("IMPORT", "Incoming hash: " + hash);

            return hash;

        } catch (Exception e) {
            Log.e("IMPORT", "Failed reading hash from URI", e);
        }

        return null;
    }

    public interface OnWedCardChangedListener {
        void onWedCardDelete(int position);
    }
}
