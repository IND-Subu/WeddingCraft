package com.subu.OpenScheme;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Base interface for all event paragraph builders
 */
interface EventParagraphBuilder {
    String buildInvitationParagraph(JSONObject eventData) throws JSONException;
    String buildDetailsParagraph(JSONObject eventData) throws JSONException;
    String buildVenueParagraph(JSONObject eventData) throws JSONException;
    String buildRSVPParagraph(JSONObject eventData) throws JSONException;
}

/**
 * Factory to create appropriate paragraph builder based on event type
 */
class ParagraphBuilderFactory {
    public static EventParagraphBuilder getBuilder(String eventType) {
        switch (eventType.toLowerCase()) {
            case "marriage":
            case "wedding":
                return new WeddingParagraphBuilder();
            case "birthday":
                return new BirthdayParagraphBuilder();
            case "anniversary":
                return new AnniversaryParagraphBuilder();
            case "event":
            case "social":
                return new SocialEventParagraphBuilder();
            default:
                return new WeddingParagraphBuilder(); // Default fallback
        }
    }
}

/**
 * WEDDING PARAGRAPH BUILDER
 */
class WeddingParagraphBuilder implements EventParagraphBuilder {

    @Override
    public String buildInvitationParagraph(JSONObject data) throws JSONException {
        StringBuilder paragraph = new StringBuilder();

        String mantra = data.optString("mantra", "");
        if (!mantra.isEmpty() && !mantra.equals("Mantras")) {
            paragraph.append(mantra).append("\n\n");
        }

        paragraph.append("With the divine blessings of Lord Ganesha and grace of our elders, ");

        String brideParents = data.optString("bride_parents", "");
        String groomParents = data.optString("groom_parents", "");

        if (!brideParents.isEmpty() || !groomParents.isEmpty()) {
            paragraph.append("the families of ");
            if (!brideParents.isEmpty()) {
                paragraph.append(brideParents);
            }
            if (!brideParents.isEmpty() && !groomParents.isEmpty()) {
                paragraph.append(" and ");
            }
            if (!groomParents.isEmpty()) {
                paragraph.append(groomParents);
            }
            paragraph.append(" ");
        }

        paragraph.append("cordially invite you to witness and bless the sacred wedding ceremony of ");

        paragraph.append(data.getString("bride"));
        String bridePosition = data.optString("bride_position", "");
        if (!bridePosition.isEmpty() && !bridePosition.equals("Choose Position")) {
            paragraph.append(", ").append(bridePosition.toLowerCase());
        }

        paragraph.append(" and ");

        paragraph.append(data.getString("groom"));
        String groomPosition = data.optString("groom_position", "");
        if (!groomPosition.isEmpty() && !groomPosition.equals("Choose Position")) {
            paragraph.append(", ").append(groomPosition.toLowerCase());
        }

        paragraph.append(".");

        return paragraph.toString();
    }

    @Override
    public String buildDetailsParagraph(JSONObject data) throws JSONException {

        String paragraph = "The auspicious wedding ceremony will be held on " +
                data.getString("date") +
                " at " +
                data.getString("time") +
                ". Your gracious presence and blessings will add joy to this sacred occasion and make it truly memorable for our families.";

        return paragraph;
    }

    @Override
    public String buildVenueParagraph(JSONObject data) throws JSONException {

        String paragraph = "The wedding will take place at " +
                data.getString("venue") +
                ". Hosted by " +
                data.getString("host") +
                ". We eagerly look forward to celebrating this joyous occasion with your esteemed presence.";

        return paragraph;
    }

    @Override
    public String buildRSVPParagraph(JSONObject data) throws JSONException {

        String paragraph = "Kindly grace the occasion with your presence and blessings. " +
                "For any queries or to confirm your attendance, please feel free to contact us at " +
                data.getString("rsvp") +
                " (" +
                data.getString("contact_type") +
                "). We sincerely hope you will join us in celebrating this sacred union.";

        return paragraph;
    }
}

/**
 * BIRTHDAY PARAGRAPH BUILDER
 */
class BirthdayParagraphBuilder implements EventParagraphBuilder {

    @Override
    public String buildInvitationParagraph(JSONObject data) throws JSONException {
        StringBuilder paragraph = new StringBuilder();

        String celebrantName = data.getString("celebrant_name");
        String age = data.optString("age", "");
        String parents = data.optString("parents", "");

        if (!parents.isEmpty()) {
            paragraph.append(parents).append(" ");
        }

        paragraph.append("joyfully invite you to celebrate the ");

        if (!age.isEmpty()) {
            paragraph.append(age);
            if (age.endsWith("1") && !age.endsWith("11")) {
                paragraph.append("st");
            } else if (age.endsWith("2") && !age.endsWith("12")) {
                paragraph.append("nd");
            } else if (age.endsWith("3") && !age.endsWith("13")) {
                paragraph.append("rd");
            } else {
                paragraph.append("th");
            }
            paragraph.append(" ");
        }

        paragraph.append("birthday of ").append(celebrantName);
        paragraph.append(". Join us for an evening filled with fun, laughter, and wonderful memories.");

        return paragraph.toString();
    }

    @Override
    public String buildDetailsParagraph(JSONObject data) throws JSONException {

        String paragraph = "The birthday celebration will be held on " +
                data.getString("date") +
                " at " +
                data.getString("time") +
                ". Your presence will make this special day even more memorable and bring extra joy to our celebration.";

        return paragraph;
    }

    @Override
    public String buildVenueParagraph(JSONObject data) throws JSONException {

        String paragraph = "The party will be held at " +
                data.getString("venue") +
                ". Hosted by " +
                data.getString("host") +
                ". We can't wait to celebrate with you and create wonderful memories together!";

        return paragraph;
    }

    @Override
    public String buildRSVPParagraph(JSONObject data) throws JSONException {

        String paragraph = "Please join us in making this day special! " +
                "Kindly confirm your attendance by contacting us at " +
                data.getString("rsvp") +
                " (" +
                data.getString("contact_type") +
                "). Looking forward to celebrating together!";

        return paragraph;
    }
}

/**
 * ANNIVERSARY PARAGRAPH BUILDER
 */
class AnniversaryParagraphBuilder implements EventParagraphBuilder {

    @Override
    public String buildInvitationParagraph(JSONObject data) throws JSONException {
        StringBuilder paragraph = new StringBuilder();

        String coupleName = data.getString("couple_name");
        String years = data.optString("years", "");
        String children = data.optString("children", "");

        if (!children.isEmpty()) {
            paragraph.append(children).append(" ");
        }

        paragraph.append("cordially invite you to celebrate the ");

        if (!years.isEmpty()) {
            paragraph.append(years);
            if (years.equals("25")) {
                paragraph.append(" (Silver)");
            } else if (years.equals("50")) {
                paragraph.append(" (Golden)");
            } else if (years.equals("60")) {
                paragraph.append(" (Diamond)");
            }
            paragraph.append(" wedding anniversary of ");
        } else {
            paragraph.append("wedding anniversary of ");
        }

        paragraph.append(coupleName);
        paragraph.append(". Join us as we commemorate this beautiful journey of love and togetherness.");

        return paragraph.toString();
    }

    @Override
    public String buildDetailsParagraph(JSONObject data) throws JSONException {

        String paragraph = "The anniversary celebration will be held on " +
                data.getString("date") +
                " at " +
                data.getString("time") +
                ". Your presence will honor this milestone and add warmth to our celebration of love and companionship.";

        return paragraph;
    }

    @Override
    public String buildVenueParagraph(JSONObject data) throws JSONException {

        String paragraph = "The celebration will take place at " +
                data.getString("venue") +
                ". Hosted by " +
                data.getString("host") +
                ". We look forward to sharing this joyous milestone with you.";

        return paragraph;
    }

    @Override
    public String buildRSVPParagraph(JSONObject data) throws JSONException {

        String paragraph = "Please grace us with your presence as we celebrate this special milestone. " +
                "Kindly confirm your attendance at " +
                data.getString("rsvp") +
                " (" +
                data.getString("contact_type") +
                "). Your blessings and presence mean the world to us.";

        return paragraph;
    }
}

/**
 * SOCIAL EVENT PARAGRAPH BUILDER (Generic events, conferences, parties, etc.)
 */
class SocialEventParagraphBuilder implements EventParagraphBuilder {

    @Override
    public String buildInvitationParagraph(JSONObject data) throws JSONException {
        StringBuilder paragraph = new StringBuilder();

        String eventName = data.getString("event_name");
        String organizer = data.optString("organizer", "");
        String description = data.optString("description", "");

        if (!organizer.isEmpty()) {
            paragraph.append(organizer).append(" ");
        }

        paragraph.append("cordially invite you to ");
        paragraph.append(eventName);
        paragraph.append(". ");

        if (!description.isEmpty()) {
            paragraph.append(description);
        } else {
            paragraph.append("Join us for an evening of networking, entertainment, and memorable experiences.");
        }

        return paragraph.toString();
    }

    @Override
    public String buildDetailsParagraph(JSONObject data) throws JSONException {

        String paragraph = "The event will be held on " +
                data.getString("date") +
                " at " +
                data.getString("time") +
                ". Your presence will make this gathering truly special and enjoyable for everyone.";

        return paragraph;
    }

    @Override
    public String buildVenueParagraph(JSONObject data) throws JSONException {

        String paragraph = "The event will take place at " +
                data.getString("venue") +
                ". Organized by " +
                data.getString("host") +
                ". We look forward to an amazing time together!";

        return paragraph;
    }

    @Override
    public String buildRSVPParagraph(JSONObject data) throws JSONException {

        String paragraph = "Please confirm your attendance to help us with the arrangements. " +
                "Contact us at " +
                data.getString("rsvp") +
                " (" +
                data.getString("contact_type") +
                "). We're excited to have you join us!";

        return paragraph;
    }
}