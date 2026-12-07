package week7;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * 一个很简单的 JSON 读取器，用来读 story.json。
 *
 * JSON 里只有这几种值：
 *   "文字"         字符串
 *   123 或 -5      整数（我们的文件里没有小数）
 *   [ 值, 值 ]     数组
 *   { "名字": 值 } 对象
 *
 * 读出来的每个值都放进一个 Json 对象里：
 *   字符串放在 text，整数放在 number，数组的元素放在 items，对象的字段放在 fields。
 * 因为数组和对象里面还可以再套数组和对象，所以 readValue() 用递归来写最自然。
 */
public class Json {
    public String text;                                        // 如果是字符串
    public int number;                                         // 如果是整数
    public ArrayList<Json> items = new ArrayList<Json>();      // 如果是数组
    public HashMap<String, Json> fields = new HashMap<String, Json>(); // 如果是对象

    // ================= 给 Story 用的取值方法 =================

    /** 取对象里的一个文字字段，例如 getText("title")。没有这个字段就报错。 */
    public String getText(String key) throws Exception {
        Json value = fields.get(key);
        if (value == null || value.text == null) {
            throw new Exception("缺少文字字段 \"" + key + "\"");
        }
        return value.text;
    }

    /** 取对象里的一个文字字段，没有的话返回 null（用于可以不写的字段）。 */
    public String getTextOrNull(String key) {
        Json value = fields.get(key);
        if (value == null) {
            return null;
        }
        return value.text;
    }

    /** 取对象里的一个整数字段，没有的话返回 defaultValue。 */
    public int getInt(String key, int defaultValue) {
        Json value = fields.get(key);
        if (value == null) {
            return defaultValue;
        }
        return value.number;
    }

    /** 取对象里的一个数组字段，没有就报错。 */
    public ArrayList<Json> getList(String key) throws Exception {
        Json value = fields.get(key);
        if (value == null) {
            throw new Exception("缺少列表 \"" + key + "\"");
        }
        return value.items;
    }

    // ================= 解析（把文字变成 Json 对象） =================

    // 解析时用到的两个变量：整段 JSON 文字，以及现在读到了第几个字符
    private static String src;
    private static int pos;

    /** 入口：把一整段 JSON 文字变成 Json 对象。 */
    public static Json parse(String text) throws Exception {
        src = text;
        pos = 0;
        Json result = null;
        try {
            result = readValue();
        } catch (StringIndexOutOfBoundsException e) {
            // charAt 越界说明文字提前结束了，一般是少了 } ] 或者引号
            error("文件意外结束，可能少了括号或引号");
        }
        skipSpaces();
        if (pos < src.length()) {
            error("JSON 结尾后面还有多余的内容");
        }
        return result;
    }

    /**
     * 从 pos 开始读一个值，读完后 pos 停在这个值的后面。
     * 看第一个字符就知道是哪种值：{ 是对象，[ 是数组，" 是字符串，数字或负号是整数。
     */
    private static Json readValue() throws Exception {
        skipSpaces();
        char c = src.charAt(pos);
        Json value = new Json();

        if (c == '{') {
            // ---- 对象：{ "key": 值, "key": 值 } ----
            pos++; // 跳过 {
            skipSpaces();
            if (src.charAt(pos) == '}') { // 空对象 {}
                pos++;
                return value;
            }
            while (true) {
                skipSpaces();
                String key = readString();       // 读字段名
                skipSpaces();
                expect(':');                     // 字段名后面必须是冒号
                Json child = readValue();        // 递归：读这个字段的值（它自己也可能是对象或数组）
                value.fields.put(key, child);
                skipSpaces();
                if (src.charAt(pos) == ',') {
                    pos++;                       // 有逗号，说明后面还有字段
                } else {
                    expect('}');                 // 没有逗号就必须是 }，对象结束
                    return value;
                }
            }
        } else if (c == '[') {
            // ---- 数组：[ 值, 值, 值 ] ----
            pos++; // 跳过 [
            skipSpaces();
            if (src.charAt(pos) == ']') { // 空数组 []
                pos++;
                return value;
            }
            while (true) {
                value.items.add(readValue());    // 递归：读一个元素
                skipSpaces();
                if (src.charAt(pos) == ',') {
                    pos++;                       // 后面还有元素
                } else {
                    expect(']');                 // 数组结束
                    return value;
                }
            }
        } else if (c == '"') {
            // ---- 字符串 ----
            value.text = readString();
        } else if (c == '-' || (c >= '0' && c <= '9')) {
            // ---- 整数：先记住开头位置，一直往后走到不是数字为止，再整段转成 int ----
            int start = pos;
            pos++;
            while (pos < src.length() && src.charAt(pos) >= '0' && src.charAt(pos) <= '9') {
                pos++;
            }
            value.number = Integer.parseInt(src.substring(start, pos));
        } else {
            error("看不懂的字符 '" + c + "'");
        }
        return value;
    }

    /** 读一个 "..." 字符串，返回引号中间的内容。处理换行、引号、反斜杠和 Unicode 编码这几种转义。 */
    private static String readString() throws Exception {
        expect('"'); // 开头的引号
        String result = "";
        while (src.charAt(pos) != '"') {
            char c = src.charAt(pos);
            pos++;
            if (c == '\\') {
                // 反斜杠后面跟着的字符有特殊意思
                char next = src.charAt(pos);
                pos++;
                if (next == 'n') {
                    result += '\n';            // \n 是换行
                } else if (next == 'u') {
                    // 反斜杠加 u 的后面 4 位是十六进制的字符编码，例如 4e2d 就是“中”
                    String hex = src.substring(pos, pos + 4);
                    result += (char) Integer.parseInt(hex, 16);
                    pos += 4;
                } else {
                    result += next;            // \" 就是 "，\\ 就是 \
                }
            } else {
                result += c;                   // 普通字符直接加上
            }
        }
        expect('"'); // 结尾的引号
        return result;
    }

    /** 跳过空格、换行和缩进。 */
    private static void skipSpaces() {
        while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) {
            pos++;
        }
    }

    /** 当前字符必须是 c，是的话跳过它，不是就报错。 */
    private static void expect(char c) throws Exception {
        if (pos >= src.length() || src.charAt(pos) != c) {
            error("这里应该是 '" + c + "'");
        }
        pos++;
    }

    /** 报错，并数一下 pos 前面有几个换行，告诉用户是第几行出错。 */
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
