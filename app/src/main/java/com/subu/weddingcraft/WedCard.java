package com.subu.weddingcraft;

import java.util.List;

public class WedCard {

    // === BASIC INFORMATION ===
    public String bride;
    public String groom;
    public String date;
    public String time;
    public String venue;
    public String host;
    public String quote;
    public String theme;

    // === FAMILY INFORMATION ===
    public String brideParents;
    public String groomParents;
    public String bridePosition;      // e.g., "Youngest Daughter"
    public String groomPosition;      // e.g., "Oldest Son"
    public String brideFullName;      // Full name with surname
    public String groomFullName;      // Full name with surname

    // === CONTACT INFORMATION ===
    public ContactInfo contactInfo;

    // === RELIGIOUS/CULTURAL ===
    public String mantra;             // Religious verse
    public String blessing;           // General blessing
    public String dress_code;         // e.g., "Traditional Indian Attire"

    // === VENUE DETAILS ===
    public VenueInfo venueInfo;

    // === CARD METADATA ===
    public String cardTitle;          // e.g., "Wedding Invitation"
    public String cardType;           // "Marriage", "Anniversary", etc.
    public long createdAt;            // Timestamp
    public String version;            // Schema version

    // === VISUAL CONTENT ===
    public List<Fold> folds;

    // === INNER CLASSES ===

    public static class ContactInfo {
        public String rsvpPhone;
        public String rsvpEmail;
        public String rsvpWhatsApp;
        public String website;
        public String contactType;    // "Mobile", "Email", "WhatsApp", etc.

        public ContactInfo() {}

        public ContactInfo(String phone, String email, String contactType) {
            this.rsvpPhone = phone;
            this.rsvpEmail = email;
            this.contactType = contactType;
        }
    }

    public static class VenueInfo {
        public String name;
        public String address;
        public String city;
        public String state;
        public String pincode;
        public String landmark;
        public String googleMapsLink;
        public String parkingInfo;

        public String getFullAddress() {
            StringBuilder sb = new StringBuilder();
            if (name != null && !name.isEmpty()) sb.append(name).append(", ");
            if (address != null && !address.isEmpty()) sb.append(address).append(", ");
            if (city != null && !city.isEmpty()) sb.append(city).append(", ");
            if (state != null && !state.isEmpty()) sb.append(state).append(" ");
            if (pincode != null && !pincode.isEmpty()) sb.append(pincode);
            return sb.toString();
        }
    }

    public static class Fold {
        public String fold;              // "front", "left", "right", "back"
        public String type;              // "cover", "content", "details", "back"
        public String backgroundColor;   // Hex color
        public String image;             // Path to image in zip
        public List<Block> blocks;       // Content blocks

        public Fold() {}

        public Fold(String fold, String type, String image) {
            this.fold = fold;
            this.type = type;
            this.image = image;
        }
    }

    public static class Block {
        public String type;              // "text", "heading", "quote", "event_list", "contact", "venue"
        public String content;           // Main content
        public TextStyle textStyle;      // Styling information
        public List<Event> events;       // For event_list type
        public ContactInfo contactInfo;  // For contact type
        public VenueInfo venueInfo;      // For venue type

        public Block() {}

        public Block(String type, String content) {
            this.type = type;
            this.content = content;
        }
    }

    public static class TextStyle {
        public String fontFamily;        // "serif", "sans-serif", "cursive", "monospace"
        public String color;             // Hex color like "#FFFFFF"
        public int size;                 // Size in SP
        public boolean bold;
        public boolean italic;
        public boolean underline;
        public String alignment;         // "left", "center", "right", "justify"
        public float letterSpacing;      // Letter spacing multiplier
        public float lineHeight;         // Line height multiplier

        public TextStyle() {
            this.fontFamily = "serif";
            this.color = "#000000";
            this.size = 16;
            this.alignment = "center";
            this.lineHeight = 1.5f;
        }

        public TextStyle(String color, int size, boolean bold) {
            this();
            this.color = color;
            this.size = size;
            this.bold = bold;
        }
    }

    public static class Event {
        public String title;             // e.g., "Mehendi Ceremony"
        public String time;              // e.g., "10:00 AM"
        public String date;              // e.g., "December 20, 2024"
        public String location;          // Venue for this specific event
        public String description;       // Optional description
        public String dress_code;        // Specific dress code for event

        public Event() {}

        public Event(String title, String time, String location) {
            this.title = title;
            this.time = time;
            this.location = location;
        }
    }

    // === HELPER METHODS ===

    public String getFullBrideName() {
        return brideFullName != null ? brideFullName : bride;
    }

    public String getFullGroomName() {
        return groomFullName != null ? groomFullName : groom;
    }

    public String getCoupleNames() {
        return bride + " & " + groom;
    }

    public boolean hasEvents() {
        if (folds == null) return false;
        for (Fold fold : folds) {
            if (fold.blocks != null) {
                for (Block block : fold.blocks) {
                    if ("event_list".equals(block.type) && block.events != null && !block.events.isEmpty()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
