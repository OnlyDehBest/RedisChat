package dev.onlynelchilling.redischat.service;

import dev.onlynelchilling.redischat.model.ChatFeatureVector;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class ChatFeatureExtractor {

    private static final Pattern URL_OR_INVITE_PATTERN = Pattern.compile(
            "(?i)(?:https?://|discord\\.gg/|discordapp\\.com/invite/|www\\.|\\b[a-z0-9-]+\\.(?:gg|com|net|org|xyz|io|me|tk)\\b)"
    );

    private static final List<String> BUILTIN_TOXIC_PATTERNS = List.of(
            "free op",
            "hack client",
            "ddos",
            "doxx",
            "kys",
            "nigg",
            "fagg"
    );

    public ChatFeatureVector extract(
            String rawMessage,
            List<String> configuredBlockedWords,
            int minCapsLength,
            float similarityScore,
            float burstRateScore
    ) {
        if (rawMessage == null || rawMessage.isEmpty()) {
            return new ChatFeatureVector(0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f);
        }

        int length = rawMessage.length();
        int letterCount = 0;
        int upperCount = 0;
        int nonSpaceCount = 0;
        int symbolOrDigitCount = 0;
        int maxRepeatRun = 1;
        int currentRepeatRun = 1;
        char previousLower = 0;
        long asciiBitmaskLow = 0L;
        long asciiBitmaskHigh = 0L;
        int uniqueCharCount = 0;

        for (int i = 0; i < length; i++) {
            char c = rawMessage.charAt(i);
            if (!Character.isWhitespace(c)) {
                nonSpaceCount++;
                if (Character.isLetter(c)) {
                    letterCount++;
                    if (Character.isUpperCase(c)) {
                        upperCount++;
                    }
                } else {
                    symbolOrDigitCount++;
                }
            }

            char lower = Character.toLowerCase(c);
            if (i > 0 && lower == previousLower) {
                currentRepeatRun++;
                if (currentRepeatRun > maxRepeatRun) {
                    maxRepeatRun = currentRepeatRun;
                }
            } else {
                currentRepeatRun = 1;
                previousLower = lower;
            }

            if (lower < 64) {
                long bit = 1L << lower;
                if ((asciiBitmaskLow & bit) == 0L) {
                    asciiBitmaskLow |= bit;
                    uniqueCharCount++;
                }
            } else if (lower < 128) {
                long bit = 1L << (lower - 64);
                if ((asciiBitmaskHigh & bit) == 0L) {
                    asciiBitmaskHigh |= bit;
                    uniqueCharCount++;
                }
            }
        }

        float capsRatio = letterCount >= minCapsLength
                ? (float) upperCount / (float) letterCount
                : 0.0f;
        float repeatedCharRatio = clamp01((maxRepeatRun - 1) / 8.0f);
        float entropyDeficit = nonSpaceCount >= 6
                ? clamp01(1.0f - ((float) uniqueCharCount / (float) Math.min(nonSpaceCount, 18)))
                : 0.0f;
        float symbolDensity = nonSpaceCount > 0
                ? clamp01((float) symbolOrDigitCount / (float) nonSpaceCount)
                : 0.0f;

        boolean hasBlockedMatch = matchesBlockedWord(rawMessage, configuredBlockedWords)
                || matchesBlockedWord(rawMessage, BUILTIN_TOXIC_PATTERNS);
        float toxicTokenScore = hasBlockedMatch ? 1.0f : 0.0f;
        float urlScore = URL_OR_INVITE_PATTERN.matcher(rawMessage).find() ? 1.0f : 0.0f;

        return new ChatFeatureVector(
                clamp01(capsRatio),
                repeatedCharRatio,
                entropyDeficit,
                symbolDensity,
                toxicTokenScore,
                urlScore,
                clamp01(similarityScore),
                clamp01(burstRateScore)
        );
    }

    public int maxConsecutiveRepeats(String message) {
        if (message == null || message.isEmpty()) {
            return 0;
        }
        int maxRun = 1;
        int currentRun = 1;
        char previous = Character.toLowerCase(message.charAt(0));
        for (int i = 1; i < message.length(); i++) {
            char current = Character.toLowerCase(message.charAt(i));
            if (current == previous) {
                currentRun++;
                if (currentRun > maxRun) {
                    maxRun = currentRun;
                }
            } else {
                currentRun = 1;
                previous = current;
            }
        }
        return maxRun;
    }

    public double capsRatio(String message, int minCapsLength) {
        if (message == null || message.isEmpty()) {
            return 0.0;
        }
        int letters = 0;
        int uppers = 0;
        for (int i = 0; i < message.length(); i++) {
            char c = message.charAt(i);
            if (Character.isLetter(c)) {
                letters++;
                if (Character.isUpperCase(c)) {
                    uppers++;
                }
            }
        }
        if (letters < minCapsLength) {
            return 0.0;
        }
        return (double) uppers / (double) letters;
    }

    public boolean matchesBlockedWord(String message, List<String> blockedWords) {
        if (message == null || message.isEmpty() || blockedWords == null || blockedWords.isEmpty()) {
            return false;
        }
        String lowerPlain = message.toLowerCase(Locale.ROOT);
        String deobfuscatedWithSpaces = deobfuscateLeetspeak(message, true);
        String deobfuscatedCompact = deobfuscateLeetspeak(message, false);

        for (String word : blockedWords) {
            if (word == null || word.isBlank()) {
                continue;
            }
            String target = word.toLowerCase(Locale.ROOT).trim();
            String compactTarget = deobfuscateLeetspeak(target, false);
            if (lowerPlain.contains(target)
                    || deobfuscatedWithSpaces.contains(target)
                    || (!compactTarget.isEmpty() && deobfuscatedCompact.contains(compactTarget))) {
                return true;
            }
        }
        return false;
    }

    public String normalizeForComparison(String message) {
        if (message == null || message.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder(message.length());
        boolean lastWasSpace = true;
        for (int i = 0; i < message.length(); i++) {
            char c = Character.toLowerCase(message.charAt(i));
            if (Character.isLetterOrDigit(c)) {
                builder.append(c);
                lastWasSpace = false;
            } else if (Character.isWhitespace(c) && !lastWasSpace) {
                builder.append(' ');
                lastWasSpace = true;
            }
        }
        int len = builder.length();
        if (len > 0 && builder.charAt(len - 1) == ' ') {
            builder.setLength(len - 1);
        }
        return builder.toString();
    }

    public double computeSimilarity(String firstNormalized, String secondNormalized) {
        if (firstNormalized == null || secondNormalized == null) {
            return 0.0;
        }
        if (firstNormalized.isEmpty() || secondNormalized.isEmpty()) {
            return 0.0;
        }
        if (firstNormalized.equals(secondNormalized)) {
            return 1.0;
        }
        int lenA = firstNormalized.length();
        int lenB = secondNormalized.length();
        int maxLen = Math.max(lenA, lenB);
        if (Math.abs(lenA - lenB) > maxLen / 2) {
            return 0.0;
        }
        int distance = levenshteinDistance(firstNormalized, secondNormalized);
        return Math.max(0.0, 1.0 - ((double) distance / (double) maxLen));
    }

    private static int levenshteinDistance(String first, String second) {
        int lenA = first.length();
        int lenB = second.length();
        int[] previousRow = new int[lenB + 1];
        int[] currentRow = new int[lenB + 1];

        for (int j = 0; j <= lenB; j++) {
            previousRow[j] = j;
        }

        for (int i = 1; i <= lenA; i++) {
            currentRow[0] = i;
            char charA = first.charAt(i - 1);
            for (int j = 1; j <= lenB; j++) {
                int cost = charA == second.charAt(j - 1) ? 0 : 1;
                int deletion = previousRow[j] + 1;
                int insertion = currentRow[j - 1] + 1;
                int substitution = previousRow[j - 1] + cost;
                currentRow[j] = Math.min(Math.min(deletion, insertion), substitution);
            }
            int[] swap = previousRow;
            previousRow = currentRow;
            currentRow = swap;
        }
        return previousRow[lenB];
    }

    private static String deobfuscateLeetspeak(String text, boolean preserveSpaces) {
        StringBuilder builder = new StringBuilder(text.length());
        char lastAppended = 0;
        for (int i = 0; i < text.length(); i++) {
            char mapped = mapLeetspeakChar(Character.toLowerCase(text.charAt(i)));
            if (mapped == 0) {
                continue;
            }
            if (mapped == ' ') {
                if (preserveSpaces && lastAppended != ' ' && !builder.isEmpty()) {
                    builder.append(' ');
                    lastAppended = ' ';
                }
                continue;
            }
            if (mapped != lastAppended) {
                builder.append(mapped);
                lastAppended = mapped;
            }
        }
        return builder.toString();
    }

    private static char mapLeetspeakChar(char c) {
        return switch (c) {
            case '0' -> 'o';
            case '1', '!' -> 'i';
            case '3' -> 'e';
            case '4', '@' -> 'a';
            case '5', '$' -> 's';
            case '7' -> 't';
            case ' ' -> ' ';
            default -> (c >= 'a' && c <= 'z') ? c : 0;
        };
    }

    private static float clamp01(float value) {
        if (value < 0.0f) {
            return 0.0f;
        }
        if (value > 1.0f) {
            return 1.0f;
        }
        return value;
    }
}
