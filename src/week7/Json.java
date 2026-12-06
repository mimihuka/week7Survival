package week7;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * 一个最简单的 JSON 读取器，用递归实现。读出来的每个值都是一个 Json 对象：
 *   - 字符串：放在 text
 *   - 整数：放在 number
 *   - 数组 [ ... ]：放在 items（ArrayList）
 *   - 对象 { "key": ... }：放在 fields（HashMap）
 * 只支持本游戏用到的写法（整数、字符串、数组、对象、true/false/null）。
 */
public class Json {
    public String text;
    public int number;
    public ArrayList<Json> items = new ArrayList<Json>();
    public HashMap<String, Json> fields = new HashMap<String, Json>();

    // ---------------- 取值的小工具 ----------------

    /** 对象里的字符串字段，没有就报错。 */
    public String getText(String key) throws Exception {
        Json v = fields.get(key);
        if (v == null || v.text == null) {
            throw new Exception("缺少文字字段 \"" + key + "\"");
        }
        return v.text;
    }

    /** 对象里的字符串字段，没有就返回 null。 */
    public String getTextOrNull(String key) {
        Json v = fields.get(key);
        if (v == null) {
            return null;
        }
        return v.text;
    }

    /** 对象里的整数字段，没有就用 fallback。 */
    public int getInt(String key, int fallback) {
        Json v = fields.get(key);
        if (v == null) {
            return fallback;
        }
        return v.number;
    }

    /** 对象里的数组字段，没有就报错。 */
    public ArrayList<Json> getList(String key) throws Exception {
        Json v = fields.get(key);
        if (v == null) {
            throw new Exception("缺少列表 \"" + key + "\"");
        }
        return v.items;
    }

    // ---------------- 解析 ----------------

    private static String src; // 正在读的整段文字
    private static int pos;    // 读到第几个字符

    public static Json parse(String text) throws Exception {
        src = text;
        pos = 0;
        Json value = null;
        try {
            value = readValue();
        } catch (StringIndexOutOfBoundsException e) {
            error("文件意外结束，可能少了括号或引号");
        }
        skipSpaces();
        if (pos < src.length()) {
            error("JSON 结尾后面还有多余的内容");
        }
        return value;
    }

    /** 读一个值。遇到 [ 或 { 时会递归调用自己去读里面的值。 */
    private static Json readValue() throws Exception {
        skipSpaces();
        if (pos >= src.length()) {
            error("文件意外结束");
        }
        char c = src.charAt(pos);
        Json value = new Json();
        if (c == '{') {
            pos++;
            skipSpaces();
            if (src.charAt(pos) == '}') {
                pos++;
                return value;
            }
            while (true) {
                skipSpaces();
                String key = readString();
                skipSpaces();
                expect(':');
                value.fields.put(key, readValue());
                skipSpaces();
                if (src.charAt(pos) == ',') {
                    pos++;
                } else {
                    expect('}');
                    return value;
                }
            }
        } else if (c == '[') {
            pos++;
            skipSpaces();
            if (src.charAt(pos) == ']') {
                pos++;
                return value;
            }
            while (true) {
                value.items.add(readValue());
                skipSpaces();
                if (src.charAt(pos) == ',') {
                    pos++;
                } else {
                    expect(']');
                    return value;
                }
            }
        } else if (c == '"') {
            value.text = readString();
        } else if (c == '-' || (c >= '0' && c <= '9')) {
            int start = pos;
            pos++;
            while (pos < src.length() && Character.isDigit(src.charAt(pos))) {
                pos++;
            }
            value.number = Integer.parseInt(src.substring(start, pos));
        } else if (src.startsWith("true", pos)) {
            pos += 4;
            value.number = 1;
        } else if (src.startsWith("false", pos)) {
            pos += 5;
        } else if (src.startsWith("null", pos)) {
            pos += 4;
            return null;
        } else {
            error("看不懂的字符 '" + c + "'");
        }
        return value;
    }

    /** 读一个 "..." 字符串，处理 \n、\"、\\ 和 \\uXXXX 这几种转义。 */
    private static String readString() throws Exception {
        expect('"');
        String result = "";
        while (pos < src.length() && src.charAt(pos) != '"') {
            char c = src.charAt(pos);
            pos++;
            if (c == '\\') {
                char e = src.charAt(pos);
                pos++;
                if (e == 'n') {
                    result += '\n';
                } else if (e == 't') {
                    result += '\t';
                } else if (e == 'u') {
                    result += (char) Integer.parseInt(src.substring(pos, pos + 4), 16);
                    pos += 4;
                } else {
                    result += e; // \" \\ \/
                }
            } else {
                result += c;
            }
        }
        expect('"');
        return result;
    }

    private static void skipSpaces() {
        while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) {
            pos++;
        }
    }

    private static void expect(char c) throws Exception {
        if (pos >= src.length() || src.charAt(pos) != c) {
            error("这里应该是 '" + c + "'");
        }
        pos++;
    }

    /** 报错时算出是第几行，方便找到写错的地方。 */
    private static void error(String message) throws Exception {
        int line = 1;
        for (int i = 0; i < pos && i < src.length(); i++) {
            if (src.charAt(i) == '\n') {
                line++;
            }
        }
        throw new Exception("第 " + line + " 行：" + message);
    }
}
