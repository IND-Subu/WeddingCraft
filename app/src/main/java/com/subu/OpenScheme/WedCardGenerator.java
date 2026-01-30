package com.subu.OpenScheme;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class WedCardGenerator {

    /**
     * Main method to generate event cards dynamically based on event type
     * @param context Android context
     * @param userData Event data in JSON format
     * @param theme Theme name (royal, elegant, etc.)
     * @param outputPath Output file path
     * @param eventType Type of event (marriage, birthday, anniversary, event)
     */
    public static void generateWedCard(Context context, JSONObject userData, String theme, String outputPath, String eventType) throws IOException, JSONException {

        // Get the appropriate paragraph builder for this event type
        EventParagraphBuilder builder = ParagraphBuilderFactory.getBuilder(eventType);

        JSONObject wedCard = new JSONObject();

        // Add all user data to the card
        wedCard.put("theme", theme);
        wedCard.put("event_type", eventType);

        // Copy all user data fields
        JSONArray names = userData.names();
        if (names != null) {
            for (int i = 0; i < names.length(); i++) {
                String key = names.getString(i);
                wedCard.put(key, userData.get(key));
            }
        }

        // Build dynamic fold structure based on event type
        JSONArray folds = buildDynamicFolds(userData, builder, eventType);
        wedCard.put("folds", folds);

        // Write to zip file
        writeCardToZip(context, wedCard, theme, outputPath);
    }

    /**
     * Backward compatibility - defaults to "marriage" type
     */
    public static void generateWedCard(Context context, JSONObject userData, String theme, String outputPath) throws IOException, JSONException {
        generateWedCard(context, userData, theme, outputPath, "marriage");
    }

    /**
     * Builds dynamic fold structure based on event type
     */
    private static JSONArray buildDynamicFolds(JSONObject userData, EventParagraphBuilder builder, String eventType) throws JSONException {
        JSONArray folds = new JSONArray();

        // FRONT FOLD - Cover Page (Dynamic based on event)
        JSONArray frontBlocks = new JSONArray();
        frontBlocks.put(makeTextBlock(getCoverText(userData, eventType)));

        String quote = userData.optString("quote", "");
        if (!quote.isEmpty()) {
            frontBlocks.put(makeQuoteBlock(quote));
        }

        folds.put(makeFold("front", frontBlocks));

        // LEFT FOLD - Events/Schedule
        JSONArray leftBlocks = new JSONArray();
        leftBlocks.put(makeHeadingBlock(getEventsHeading(eventType)));

        JSONArray events = userData.optJSONArray("events");
        if (events != null && events.length() > 0) {
            leftBlocks.put(makeEventListBlock(events));
        } else {
            leftBlocks.put(makeTextBlock("Please join us for this special celebration."));
        }

        folds.put(makeFold("left", leftBlocks));

        // RIGHT FOLD - Main Details (Dynamic paragraphs)
        JSONArray rightBlocks = new JSONArray();
        rightBlocks.put(makeHeadingBlock(getMainHeading(eventType)));

        // Build all three dynamic paragraphs
        try {
            rightBlocks.put(makeTextBlock(builder.buildInvitationParagraph(userData)));
            rightBlocks.put(makeTextBlock(builder.buildDetailsParagraph(userData)));
            rightBlocks.put(makeTextBlock(builder.buildVenueParagraph(userData)));
        } catch (JSONException e) {
            Log.e("WedCardGenerator", "Error building paragraphs", e);
            rightBlocks.put(makeTextBlock("We cordially invite you to join us for this special occasion."));
        }

        folds.put(makeFold("right", rightBlocks));

        // BACK FOLD - RSVP Information
        JSONArray backBlocks = new JSONArray();
        backBlocks.put(makeHeadingBlock("RSVP"));

        try {
            backBlocks.put(makeTextBlock(builder.buildRSVPParagraph(userData)));
        } catch (JSONException e) {
            Log.e("WedCardGenerator", "Error building RSVP", e);
            String rsvp = userData.optString("rsvp", "");
            if (!rsvp.isEmpty()) {
                backBlocks.put(makeTextBlock("Please contact us at " + rsvp));
            }
        }

        folds.put(makeFold("back", backBlocks));

        return folds;
    }

    /**
     * Get cover text based on event type
     */
    private static String getCoverText(JSONObject userData, String eventType) throws JSONException {
        switch (eventType.toLowerCase()) {
            case "marriage":
            case "wedding":
                return userData.getString("bride") + " ❤️ " + userData.getString("groom");

            case "birthday":
                return "Happy Birthday\n" + userData.getString("celebrant_name");

            case "anniversary":
                String years = userData.optString("years", "");
                String text = userData.getString("couple_name");
                if (!years.isEmpty()) {
                    text += "\n" + years + " Years Together";
                }
                return text;

            case "event":
            case "social":
                return userData.getString("event_name");

            default:
                return "Special Celebration";
        }
    }

    /**
     * Get events heading based on event type
     */
    private static String getEventsHeading(String eventType) {
        switch (eventType.toLowerCase()) {
            case "marriage":
            case "wedding":
                return "Wedding Events";
            case "birthday":
                return "Party Schedule";
            case "anniversary":
                return "Celebration Events";
            default:
                return "Event Schedule";
        }
    }

    /**
     * Get main heading based on event type
     */
    private static String getMainHeading(String eventType) {
        switch (eventType.toLowerCase()) {
            case "marriage":
            case "wedding":
                return "Wedding Invitation";
            case "birthday":
                return "Birthday Invitation";
            case "anniversary":
                return "Anniversary Invitation";
            case "event":
            case "social":
                return "Event Invitation";
            default:
                return "Invitation";
        }
    }

    /**
     * Write the card data to a zip file
     */
    private static void writeCardToZip(Context context, JSONObject wedCard, String theme, String outputPath) throws IOException, JSONException {
        try (ZipOutputStream zos = new ZipOutputStream(new BufferedOutputStream(Files.newOutputStream(Paths.get(outputPath))))) {
            // Write card.json
            ZipEntry cardEntry = new ZipEntry("card.json");
            zos.putNextEntry(cardEntry);
            zos.write(wedCard.toString(4).getBytes());
            zos.closeEntry();

            // Write fold images
            String[] foldNames = {"front", "left", "right", "back"};
            for (String fold : foldNames) {
                try (InputStream is = context.getAssets().open(theme + "/" + fold + ".jpg")) {
                    ZipEntry imgEntry = new ZipEntry("images/" + fold + ".jpg");
                    zos.putNextEntry(imgEntry);
                    copyStream(is, zos);
                    zos.closeEntry();
                } catch (IOException e) {
                    Log.e("WedCardGenerator", "Missing image for " + fold, e);
                }
            }
        }
    }

    // Helper methods for creating JSON blocks

    private static void copyStream(InputStream is, ZipOutputStream zos) throws IOException {
        byte[] buffer = new byte[4096];
        int length;
        while ((length = is.read(buffer)) > 0) {
            zos.write(buffer, 0, length);
        }
    }

    private static JSONObject makeTextBlock(String text) throws JSONException {
        JSONObject block = new JSONObject();
        block.put("type", "text");
        block.put("content", text);
        return block;
    }

    private static JSONObject makeQuoteBlock(String quote) throws JSONException {
        JSONObject block = new JSONObject();
        block.put("type", "quote");
        block.put("content", quote);
        return block;
    }

    private static JSONObject makeHeadingBlock(String heading) throws JSONException {
        JSONObject block = new JSONObject();
        block.put("type", "heading");
        block.put("content", heading);
        return block;
    }

    private static JSONObject makeEventListBlock(JSONArray events) throws JSONException {
        JSONObject block = new JSONObject();
        block.put("type", "event_list");
        block.put("events", events);
        return block;
    }

    private static JSONObject makeFold(String foldName, JSONArray blocks) throws JSONException {
        JSONObject fold = new JSONObject();
        fold.put("fold", foldName);
        fold.put("image", "images/" + foldName + ".jpg");
        fold.put("blocks", blocks);
        return fold;
    }
}