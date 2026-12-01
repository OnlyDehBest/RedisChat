package dev.onlynelchilling.redischat.text;

public final class LegacyToMiniMessageConverter {

    private static final String[] COLOR_TAGS = new String[128];
    private static final String[] DECORATION_TAGS = new String[128];

    static {
        registerColor('0', "<black>");
        registerColor('1', "<dark_blue>");
        registerColor('2', "<dark_green>");
        registerColor('3', "<dark_aqua>");
        registerColor('4', "<dark_red>");
        registerColor('5', "<dark_purple>");
        registerColor('6', "<gold>");
        registerColor('7', "<gray>");
        registerColor('8', "<dark_gray>");
        registerColor('9', "<blue>");
        registerColor('a', "<green>");
        registerColor('b', "<aqua>");
        registerColor('c', "<red>");
        registerColor('d', "<light_purple>");
        registerColor('e', "<yellow>");
        registerColor('f', "<white>");

        registerDecoration('k', "<obfuscated>");
        registerDecoration('l', "<bold>");
        registerDecoration('m', "<strikethrough>");
        registerDecoration('n', "<underlined>");
        registerDecoration('o', "<italic>");
    }

    private static void registerColor(char code, String tag) {
        COLOR_TAGS[code] = tag;
        COLOR_TAGS[Character.toUpperCase(code)] = tag;
    }

    private static void registerDecoration(char code, String tag) {
        DECORATION_TAGS[code] = tag;
        DECORATION_TAGS[Character.toUpperCase(code)] = tag;
    }

    public String convert(String input) {
        return convert(input, true, true);
    }

    public String convert(String input, boolean hexColors, boolean legacyColors) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        int length = input.length();
        StringBuilder builder = new StringBuilder(length + 32);

        for (int i = 0; i < length; i++) {
            char current = input.charAt(i);

            if (current == '\\' && i + 1 < length) {
                char escaped = input.charAt(i + 1);
                if (escaped == '&' || escaped == '§') {
                    builder.append(escaped);
                    i++;
                    continue;
                }
            }

            if (current == '<') {
                int closingTagIndex = findValidMiniMessageTagEnd(input, i);
                if (closingTagIndex != -1) {
                    builder.append(input, i, closingTagIndex + 1);
                    i = closingTagIndex;
                } else {
                    builder.append("\\<");
                }
                continue;
            }

            if ((current == '&' || current == '§') && i + 1 < length) {
                char next = input.charAt(i + 1);

                if (hexColors && next == '#' && i + 7 < length && isHexRange(input, i + 2, 6)) {
                    builder.append("<reset><#");
                    appendLowerHex(builder, input, i + 2, 6);
                    builder.append('>');
                    i += 7;
                    continue;
                }

                if (hexColors && (next == 'x' || next == 'X') && i + 13 < length && isBungeeHex(input, i + 2)) {
                    builder.append("<reset><#");
                    for (int offset = 3; offset <= 13; offset += 2) {
                        builder.append(Character.toLowerCase(input.charAt(i + offset)));
                    }
                    builder.append('>');
                    i += 13;
                    continue;
                }

                if (legacyColors && next < 128) {
                    String colorTag = COLOR_TAGS[next];
                    if (colorTag != null) {
                        if (!builder.isEmpty()) {
                            builder.append("<reset>");
                        }
                        builder.append(colorTag);
                        i++;
                        continue;
                    }

                    String decorationTag = DECORATION_TAGS[next];
                    if (decorationTag != null) {
                        builder.append(decorationTag);
                        i++;
                        continue;
                    }

                    if (next == 'r' || next == 'R') {
                        builder.append("<reset>");
                        i++;
                        continue;
                    }
                }
            }

            builder.append(current);
        }

        return builder.toString();
    }

    private static int findValidMiniMessageTagEnd(String text, int start) {
        int length = text.length();
        int index = start + 1;
        if (index >= length) {
            return -1;
        }
        if (text.charAt(index) == '/') {
            index++;
            if (index >= length) {
                return -1;
            }
        }
        char firstTagChar = text.charAt(index);
        if (!isTagStartChar(firstTagChar)) {
            return -1;
        }
        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;
        for (int i = index; i < length; i++) {
            char c = text.charAt(i);
            if (c == '\'' && !inDoubleQuotes) {
                inSingleQuotes = !inSingleQuotes;
                continue;
            }
            if (c == '"' && !inSingleQuotes) {
                inDoubleQuotes = !inDoubleQuotes;
                continue;
            }
            if (!inSingleQuotes && !inDoubleQuotes) {
                if (c == '>') {
                    return i;
                }
                if (c == '<' || c == ' ') {
                    return -1;
                }
            }
        }
        return -1;
    }

    private static boolean isTagStartChar(char c) {
        return (c >= 'a' && c <= 'z')
                || (c >= 'A' && c <= 'Z')
                || c == '#'
                || c == '!'
                || c == '_';
    }

    private static boolean isHexRange(String text, int start, int count) {
        for (int i = 0; i < count; i++) {
            if (!isHexDigit(text.charAt(start + i))) {
                return false;
            }
        }
        return true;
    }

    private static boolean isBungeeHex(String text, int start) {
        for (int i = 0; i < 12; i += 2) {
            char prefix = text.charAt(start + i);
            char hex = text.charAt(start + i + 1);
            if ((prefix != '&' && prefix != '§') || !isHexDigit(hex)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isHexDigit(char c) {
        return (c >= '0' && c <= '9')
                || (c >= 'a' && c <= 'f')
                || (c >= 'A' && c <= 'F');
    }

    private static void appendLowerHex(StringBuilder builder, String text, int start, int count) {
        for (int i = 0; i < count; i++) {
            builder.append(Character.toLowerCase(text.charAt(start + i)));
        }
    }
}
