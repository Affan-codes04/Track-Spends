//package com.example.trackspends.utils;
//
//import java.text.ParseException;
//import java.text.SimpleDateFormat;
//import java.util.Date;
//import java.util.Locale;
//import java.util.regex.Matcher;
//import java.util.regex.Pattern;
//import java.util.Calendar;
//
//public class SmsParser {
//
//    public static ParsedTransaction parseSms(String sms) {
//        ParsedTransaction transaction = new ParsedTransaction();
//
//        String lower = sms.toLowerCase();
//
//        // ✅ Transaction Type
//        if (lower.contains("debited") || lower.contains("paid") || lower.contains("sent") || lower.contains("withdrawn")) {
//            transaction.setType("sent");
//        } else if (lower.contains("credited") || lower.contains("received") || lower.contains("deposited")) {
//            transaction.setType("received");
//        } else {
//            transaction.setType("unknown");
//        }
//
//        // ✅ Amount Extraction
//        String amountRegex = "(?:₹|rs\\.?)[\\s]*([0-9,]+(?:\\.\\d{1,2})?)";
//        Matcher amtMatcher = Pattern.compile(amountRegex, Pattern.CASE_INSENSITIVE).matcher(sms);
//        if (amtMatcher.find()) {
//            try {
//                transaction.setAmount(Double.parseDouble(amtMatcher.group(1).replace(",", "")));
//            } catch (Exception e) {
//                transaction.setAmount(0);
//            }
//        }
//
//        // ✅ Date + optional time Extraction
//        // dateRegex captures date-like tokens; timeRegex captures hh:mm or hh:mm AM/PM
//        String dateRegex = "(\\d{1,2}[-/][A-Za-z]{3,9}[-/]\\d{2,4}|\\d{1,2}[-/]\\d{1,2}[-/]\\d{2,4})";
//        String timeRegex = "(\\d{1,2}:\\d{2}\\s?(?:am|pm|AM|PM)?)";
//
//        Matcher dateMatcher = Pattern.compile(dateRegex).matcher(sms);
//        Matcher timeMatcher = Pattern.compile(timeRegex).matcher(sms);
//
//        Date parsedDate = null;
//        if (dateMatcher.find()) {
//            String dateStr = dateMatcher.group(1);
//            parsedDate = parseDateFromString(dateStr);
//
//            // if we found a date, try to parse time and merge
//            if (parsedDate != null && timeMatcher.find()) {
//                String timeStr = timeMatcher.group(1);
//                Date merged = mergeDateAndTime(parsedDate, timeStr);
//                if (merged != null) parsedDate = merged;
//            }
//            // set parsed date (may have midnight if no time)
//            transaction.setDate(parsedDate);
//        } else {
//            // IMPORTANT: do NOT set new Date() here — leave it null to indicate "no date in body"
//            transaction.setDate(null);
//        }
//
//        // ✅ Extract Name / Merchant
//        String name = extractMerchantName(sms);
//        transaction.setName(name != null ? name : "Unknown");
//
//        // ✅ Smart Categorization
//        transaction.setCategory(determineCategory(lower, name));
//
//        // ✅ Save raw SMS
//        transaction.setRaw(sms);
//
//        return transaction;
//    }
//
//    // --- Helper: Try different date formats ---
//    private static Date parseDateFromString(String dateStr) {
//        String[] formats = {
//                "dd-MM-yy", "dd-MM-yyyy",
//                "dd/MM/yy", "dd/MM/yyyy",
//                "dd-MMM-yy", "dd-MMM-yyyy",
//                "d-MMM-yy", "d-MMM-yyyy",
//                "d/MM/yy", "d/MM/yyyy"
//        };
//        for (String fmt : formats) {
//            try {
//                return new SimpleDateFormat(fmt, Locale.ENGLISH).parse(dateStr);
//            } catch (ParseException ignored) {}
//        }
//        return null;
//    }
//
//    // --- Merge time string (like "10:23 PM") into a Date that already has a date part ---
//    private static Date mergeDateAndTime(Date datePart, String timeStr) {
//        try {
//            // normalize time string
//            timeStr = timeStr.trim().toUpperCase();
//            SimpleDateFormat timeFmt;
//            if (timeStr.matches(".*(AM|PM)$")) {
//                timeFmt = new SimpleDateFormat("hh:mm a", Locale.ENGLISH);
//            } else {
//                timeFmt = new SimpleDateFormat("HH:mm", Locale.ENGLISH);
//            }
//            Date time = timeFmt.parse(timeStr);
//
//            Calendar calDate = Calendar.getInstance();
//            calDate.setTime(datePart);
//
//            Calendar calTime = Calendar.getInstance();
//            calTime.setTime(time);
//
//            calDate.set(Calendar.HOUR_OF_DAY, calTime.get(Calendar.HOUR_OF_DAY));
//            calDate.set(Calendar.MINUTE, calTime.get(Calendar.MINUTE));
//            calDate.set(Calendar.SECOND, 0);
//            calDate.set(Calendar.MILLISECOND, 0);
//
//            return calDate.getTime();
//        } catch (Exception e) {
//            return null;
//        }
//    }
//
//    // --- Helper: Extract merchant or person name from text ---
//    private static String extractMerchantName(String sms) {
//        // "to RAJESHKUMAR", "at AMAZON", "from ZOMATO"
//        String regex = "(?i)(?:to|from|at|in favour of|in favour|for)\\s+([A-Za-z0-9 ._-]{2,40})";
//        Matcher matcher = Pattern.compile(regex).matcher(sms);
//        if (matcher.find()) {
//            String rawName = matcher.group(1).trim();
//            // Clean unwanted trailing parts
//            rawName = rawName.replaceAll("\\s?UPI.*", "").replaceAll("\\.$", "").trim();
//            return capitalizeWords(rawName);
//        }
//
//        // Try UPI ID if merchant name not found
//        Matcher upiMatcher = Pattern.compile("(?i)([a-z0-9._-]+@[a-z]+)").matcher(sms);
//        if (upiMatcher.find()) return upiMatcher.group(1);
//
//        return null;
//    }
//
//    // --- Helper: Capitalize words ---
//    private static String capitalizeWords(String input) {
//        String[] parts = input.split(" ");
//        StringBuilder sb = new StringBuilder();
//        for (String p : parts) {
//            if (p.length() > 0)
//                sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1).toLowerCase()).append(" ");
//        }
//        return sb.toString().trim();
//    }
//
//    // --- Helper: Categorization ---
//    private static String determineCategory(String lower, String name) {
//        if (lower.contains("zomato") || lower.contains("swiggy") || lower.contains("hotel") || lower.contains("restaurant"))
//            return "Food";
//        if (lower.contains("amazon") || lower.contains("flipkart") || lower.contains("myntra") || lower.contains("ajio"))
//            return "Shopping";
//        if (lower.contains("bill") || lower.contains("electricity") || lower.contains("water") || lower.contains("broadband"))
//            return "Bills";
//        if (lower.contains("netflix") || lower.contains("spotify") || lower.contains("hotstar") || lower.contains("youtube"))
//            return "Subscriptions";
//        if (lower.contains("pharmacy") || lower.contains("medical") || lower.contains("chemist") || (name != null && name.toLowerCase().contains("apollo")))
//            return "Pharmacy";
//        if (lower.contains("petrol") || lower.contains("fuel") || lower.contains("bpcl") || lower.contains("hpcl") || lower.contains("oil"))
//            return "Travel";
//        if (lower.contains("upi") || lower.contains("transfer"))
//            return "UPI Transfer";
//        if (lower.contains("salary") || lower.contains("credited"))
//            return "Income";
//        return "Misc";
//    }
//
//    // ✅ Data Model
//    public static class ParsedTransaction {
//        private double amount;
//        private String name;
//        private String type;
//        private String category;
//        private Date date;     // can be null if not present in SMS body
//        private String displayDate;  // add this new field + getter/setter
//
//        private String raw;
//
//        public double getAmount() { return amount; }
//        public void setAmount(double amount) { this.amount = amount; }
//
//        public String getName() { return name; }
//        public void setName(String name) { this.name = name; }
//
//        public String getType() { return type; }
//        public void setType(String type) { this.type = type; }
//
//        public String getCategory() { return category; }
//        public void setCategory(String category) { this.category = category; }
//
//        public Date getDate() { return date; }
//        public void setDate(Date date) { this.date = date; }
//        public String getDisplayDate() { return displayDate; }
//        public void setDisplayDate(String displayDate) { this.displayDate = displayDate; }
//
//
//        public String getRaw() { return raw; }
//        public void setRaw(String raw) { this.raw = raw; }
//    }
//}
//
//

package com.example.trackspends.utils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.*;

public class SmsParser {

    public static ParsedTransaction parseSms(String sms) {
        ParsedTransaction transaction = new ParsedTransaction();
        String lower = sms.toLowerCase(Locale.ENGLISH);

        // ✅ Step 1: Early exit for known non-transactional phrases
        if (isNonTransactional(lower)) {
            transaction.setType("ignore");
            transaction.setCategory("Ignored");
            transaction.setRaw(sms);
            return transaction;
        }

        // ✅ Step 2: Transaction Type
        if (lower.contains("debited") || lower.contains("paid") || lower.contains("sent") || lower.contains("withdrawn") || lower.contains("purchased")) {
            transaction.setType("sent");
        } else if (lower.contains("credited") || lower.contains("received") || lower.contains("deposited") || lower.contains("added")) {
            transaction.setType("received");
        } else if (lower.contains("refunded") || lower.contains("reversed") || lower.contains("returned")) {
            transaction.setType("refund");
        } else {
            transaction.setType("unknown");
        }

        // ✅ Step 3: Amount Extraction (supports ₹, Rs., or INR)
        String amountRegex = "(?:inr|₹|rs\\.?)[\\s]*([0-9,]+(?:\\.\\d{1,2})?)";
        Matcher amtMatcher = Pattern.compile(amountRegex, Pattern.CASE_INSENSITIVE).matcher(sms);
        if (amtMatcher.find()) {
            try {
                transaction.setAmount(Double.parseDouble(amtMatcher.group(1).replace(",", "")));
            } catch (Exception e) {
                transaction.setAmount(0);
            }
        } else {
            transaction.setAmount(0);
        }

        // ✅ Step 4: Date & Time Extraction
        String dateRegex = "(\\d{1,2}[-/][A-Za-z]{3,9}[-/]\\d{2,4}|\\d{1,2}[-/]\\d{1,2}[-/]\\d{2,4})";
        String timeRegex = "(\\d{1,2}:\\d{2}\\s?(?:am|pm|AM|PM)?)";

        Matcher dateMatcher = Pattern.compile(dateRegex).matcher(sms);
        Matcher timeMatcher = Pattern.compile(timeRegex).matcher(sms);

        Date parsedDate = null;
        if (dateMatcher.find()) {
            String dateStr = dateMatcher.group(1);
            parsedDate = parseDateFromString(dateStr);

            if (parsedDate != null && timeMatcher.find()) {
                String timeStr = timeMatcher.group(1);
                Date merged = mergeDateAndTime(parsedDate, timeStr);
                if (merged != null) parsedDate = merged;
            }
            transaction.setDate(parsedDate);
        } else {
            transaction.setDate(null);
        }

        // ✅ Step 5: Merchant/Entity Extraction
        String name = extractMerchantName(sms);
        transaction.setName(name != null ? name : "Unknown");

        // ✅ Step 6: Categorization
        transaction.setCategory(determineCategory(lower, name));

        // ✅ Save Raw SMS
        transaction.setRaw(sms);

        return transaction;
    }

    // 🚫 Ignore spammy or non-transactional messages
    private static boolean isNonTransactional(String lower) {
        String[] ignorePatterns = {
                "mandate", "autopay", "revoked", "cancelled", "request", "failed", "declined",
                "reward", "cashback", "otp", "verification", "offer", "points", "loan",
                "emi", "insurance", "credit card due", "limit", "balance enquiry",
                "bill generated", "statement", "e-statement", "alert", "newsletter"
        };
        for (String s : ignorePatterns) {
            if (lower.contains(s)) return true;
        }
        return false;
    }

    // --- Helper: Date parsing ---
    private static Date parseDateFromString(String dateStr) {
        String[] formats = {
                "dd-MM-yy", "dd-MM-yyyy",
                "dd/MM/yy", "dd/MM/yyyy",
                "dd-MMM-yy", "dd-MMM-yyyy",
                "d-MMM-yy", "d-MMM-yyyy",
                "d/MM/yy", "d/MM/yyyy"
        };
        for (String fmt : formats) {
            try {
                return new SimpleDateFormat(fmt, Locale.ENGLISH).parse(dateStr);
            } catch (ParseException ignored) {}
        }
        return null;
    }

    // --- Merge time string (like "10:23 PM") into a Date ---
    private static Date mergeDateAndTime(Date datePart, String timeStr) {
        try {
            timeStr = timeStr.trim().toUpperCase(Locale.ENGLISH);
            SimpleDateFormat timeFmt = timeStr.matches(".*(AM|PM)$")
                    ? new SimpleDateFormat("hh:mm a", Locale.ENGLISH)
                    : new SimpleDateFormat("HH:mm", Locale.ENGLISH);
            Date time = timeFmt.parse(timeStr);

            Calendar calDate = Calendar.getInstance();
            calDate.setTime(datePart);

            Calendar calTime = Calendar.getInstance();
            calTime.setTime(time);

            calDate.set(Calendar.HOUR_OF_DAY, calTime.get(Calendar.HOUR_OF_DAY));
            calDate.set(Calendar.MINUTE, calTime.get(Calendar.MINUTE));
            calDate.set(Calendar.SECOND, 0);
            calDate.set(Calendar.MILLISECOND, 0);

            return calDate.getTime();
        } catch (Exception e) {
            return datePart; // fallback to date only
        }
    }

    // --- Merchant/Person name extraction ---
    private static String extractMerchantName(String sms) {
        // common patterns
        String regex = "(?i)(?:to|from|at|via|for)\\s+([A-Za-z0-9 ._-]{2,40})";
        Matcher matcher = Pattern.compile(regex).matcher(sms);
        if (matcher.find()) {
            String rawName = matcher.group(1).trim();
            rawName = rawName.replaceAll("\\s?UPI.*", "").replaceAll("\\.$", "").trim();
            return capitalizeWords(rawName);
        }

        // fallback: detect UPI ID
        Matcher upiMatcher = Pattern.compile("(?i)([a-z0-9._-]+@[a-z]+)").matcher(sms);
        if (upiMatcher.find()) return upiMatcher.group(1);

        return null;
    }

    // --- Word capitalization helper ---
    private static String capitalizeWords(String input) {
        String[] parts = input.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!p.isEmpty())
                sb.append(Character.toUpperCase(p.charAt(0)))
                        .append(p.substring(1).toLowerCase()).append(" ");
        }
        return sb.toString().trim();
    }

    // --- Smart categorization ---
    private static String determineCategory(String lower, String name) {
        if (lower.contains("zomato") || lower.contains("swiggy") || lower.contains("hotel") || lower.contains("restaurant"))
            return "Food";
        if (lower.contains("amazon") || lower.contains("flipkart") || lower.contains("myntra") || lower.contains("ajio"))
            return "Shopping";
        if (lower.contains("bill") || lower.contains("electricity") || lower.contains("wifi") || lower.contains("broadband"))
            return "Bills";
        if (lower.contains("netflix") || lower.contains("spotify") || lower.contains("hotstar") || lower.contains("youtube"))
            return "Subscriptions";
        if (lower.contains("pharmacy") || lower.contains("medical") || lower.contains("chemist") || (name != null && name.toLowerCase().contains("apollo")))
            return "Pharmacy";
        if (lower.contains("petrol") || lower.contains("fuel") || lower.contains("bpcl") || lower.contains("hpcl"))
            return "Travel";
        if (lower.contains("upi") || lower.contains("@"))
            return "UPI Transfer";
        if (lower.contains("salary") || (lower.contains("credited") && lower.contains("a/c")))
            return "Income";
        if (lower.contains("refund") || lower.contains("reversed"))
            return "Refund";
        return "Misc";
    }

    // ✅ Data Model
    public static class ParsedTransaction {
        private double amount;
        private String name;
        private String type;
        private String category;
        private Date date;
        private String displayDate;
        private String raw;

        public double getAmount() { return amount; }
        public void setAmount(double amount) { this.amount = amount; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }

        public Date getDate() { return date; }
        public void setDate(Date date) { this.date = date; }

        public String getDisplayDate() { return displayDate; }
        public void setDisplayDate(String displayDate) { this.displayDate = displayDate; }

        public String getRaw() { return raw; }
        public void setRaw(String raw) { this.raw = raw; }
    }
}
