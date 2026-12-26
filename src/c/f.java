package c;

import java.io.IOException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.function.BiConsumer;
import ni.shikatu.kotlinx.serialization.json.internal.AbstractJsonLexerKt;
import ni.shikatu.okhttp3.internal.http.HttpStatusCodesKt;

public final class f {

    /* renamed from: a, reason: collision with root package name */
    public final String f36a;

    /* renamed from: b, reason: collision with root package name */
    public int f37b;

    public f(String str) {
        this.f36a = str;
    }

    public static void a(final String str, final BiConsumer biConsumer) throws IOException {
        final f fVar = new f(str);
        fVar.b();
        fVar.b(AbstractJsonLexerKt.BEGIN_LIST);
        BiConsumer biConsumer2 = new BiConsumer() {
            @Override
            public final void accept(Object obj, Object obj2) {
                biConsumer.accept(str.substring(((Integer) obj).intValue(), fVar.f37b), obj2);
            }
        };
        fVar.b();
        if (!fVar.a(AbstractJsonLexerKt.END_LIST)) {
            while (true) {
                fVar.b();
                biConsumer2.accept(Integer.valueOf(fVar.f37b), fVar.b(32));
                fVar.b();
                if (fVar.a(AbstractJsonLexerKt.END_LIST)) {
                    break;
                } else {
                    fVar.b(AbstractJsonLexerKt.COMMA);
                }
            }
        }
        fVar.a();
    }

    // Reads one JSON value; a(String) always throws.
    public final Serializable b(int depth) throws IOException {
        if (depth < 0) {
            a("JSON nesting limit exceeded");
            throw null;
        }
        b();
        if (this.f37b >= this.f36a.length()) {
            a("Missing value");
            throw null;
        }
        char first = this.f36a.charAt(this.f37b);
        if (first == '{') {
            this.f37b++;
            LinkedHashMap object = new LinkedHashMap();
            b();
            if (a('}')) {
                return object;
            }
            while (true) {
                b();
                if (this.f37b >= this.f36a.length() || this.f36a.charAt(this.f37b) != '"') {
                    a("Object key expected");
                    throw null;
                }
                String key = c();
                if (object.containsKey(key)) {
                    a("Duplicate key: " + key);
                    throw null;
                }
                b();
                b(':');
                object.put(key, b(depth - 1));
                b();
                if (a('}')) {
                    return object;
                }
                b(',');
            }
        }
        if (first == '[') {
            return a(depth - 1);
        }
        if (first == '"') {
            return c();
        }
        if (first != '-' && !Character.isDigit(first)) {
            if (this.f36a.startsWith("true", this.f37b)) {
                this.f37b += "true".length();
                return Boolean.TRUE;
            }
            if (this.f36a.startsWith("false", this.f37b)) {
                this.f37b += "false".length();
                return Boolean.FALSE;
            }
            if (this.f36a.startsWith("null", this.f37b)) {
                this.f37b += "null".length();
                return null;
            }
            a("Unexpected token");
            throw null;
        }
        int start = this.f37b;
        if (a('-') && this.f37b >= this.f36a.length()) {
            a("Truncated number");
            throw null;
        }
        if (a('0')) {
            if (digit()) {
                a("Leading zero");
                throw null;
            }
        } else {
            if (!digit()) {
                a("Invalid number");
                throw null;
            }
            digits();
        }
        boolean decimal = false;
        if (a('.')) {
            if (!digit()) {
                a("Invalid fraction");
                throw null;
            }
            digits();
            decimal = true;
        }
        if (this.f37b < this.f36a.length() && (this.f36a.charAt(this.f37b) == 'e' || this.f36a.charAt(this.f37b) == 'E')) {
            this.f37b++;
            if (this.f37b < this.f36a.length() && (this.f36a.charAt(this.f37b) == '+' || this.f36a.charAt(this.f37b) == '-')) {
                this.f37b++;
            }
            if (!digit()) {
                a("Invalid exponent");
                throw null;
            }
            digits();
            decimal = true;
        }
        try {
            String number = this.f36a.substring(start, this.f37b);
            if (decimal) {
                return Double.valueOf(number);
            }
            return Long.valueOf(number);
        } catch (NumberFormatException e) {
            a("Invalid number");
            throw null;
        }
    }

    // Both helpers are inlined at every use in the bytecode.
    private boolean digit() {
        return this.f37b < this.f36a.length() && Character.isDigit(this.f36a.charAt(this.f37b));
    }

    private void digits() {
        while (digit()) {
            this.f37b++;
        }
    }

    public final String c() throws IOException {
        b('\"');
        StringBuilder sb = new StringBuilder();
        while (this.f37b < this.f36a.length()) {
            String str = this.f36a;
            int i = this.f37b;
            this.f37b = i + 1;
            char charAt = str.charAt(i);
            if (charAt == '\"') {
                return sb.toString();
            }
            if (charAt < ' ') {
                a("Control character in string");
                throw null;
            }
            if (charAt != '\\') {
                sb.append(charAt);
            } else if (this.f37b < this.f36a.length()) {
                String str2 = this.f36a;
                int i2 = this.f37b;
                this.f37b = i2 + 1;
                char charAt2 = str2.charAt(i2);
                switch (charAt2) {
                    case '\"':
                    case '/':
                    case '\\':
                        sb.append(charAt2);
                        break;
                    case 'b':
                        sb.append('\b');
                        break;
                    case HttpStatusCodesKt.HTTP_PROCESSING /* 102 */:
                        sb.append('\f');
                        break;
                    case 'n':
                        sb.append('\n');
                        break;
                    case 'r':
                        sb.append('\r');
                        break;
                    case 't':
                        sb.append('\t');
                        break;
                    case 'u':
                        if (this.f37b + 4 <= this.f36a.length()) {
                            try {
                                String str3 = this.f36a;
                                int i3 = this.f37b;
                                sb.append((char) Integer.parseInt(str3.substring(i3, i3 + 4), 16));
                                this.f37b += 4;
                                break;
                            } catch (NumberFormatException e) {
                                a("Invalid unicode escape");
                                throw null;
                            }
                        } else {
                            a("Truncated unicode escape");
                            throw null;
                        }
                    default:
                        a("Invalid escape");
                        throw null;
                }
            } else {
                a("Truncated escape");
                throw null;
            }
        }
        a("Unterminated string");
        throw null;
    }

    public final void a() throws IOException {
        b();
        if (this.f37b == this.f36a.length()) {
            return;
        }
        a("Trailing data");
        throw null;
    }

    public final ArrayList a(int i) throws IOException {
        this.f37b++;
        final ArrayList arrayList = new ArrayList();
        BiConsumer biConsumer = new BiConsumer() {
            @Override
            public final void accept(Object obj, Object obj2) {
                arrayList.add(obj2);
            }
        };
        b();
        if (!a(AbstractJsonLexerKt.END_LIST)) {
            while (true) {
                b();
                biConsumer.accept(Integer.valueOf(this.f37b), b(i));
                b();
                if (a(AbstractJsonLexerKt.END_LIST)) {
                    break;
                }
                b(AbstractJsonLexerKt.COMMA);
            }
        }
        return arrayList;
    }

    public final boolean a(char c2) {
        if (this.f37b >= this.f36a.length() || this.f36a.charAt(this.f37b) != c2) {
            return false;
        }
        this.f37b++;
        return true;
    }

    public final void a(String str) throws IOException {
        throw new IOException(str + " at JSON offset " + this.f37b);
    }

    public final void b() {
        while (this.f37b < this.f36a.length()) {
            char charAt = this.f36a.charAt(this.f37b);
            if (charAt != ' ' && charAt != '\n' && charAt != '\r' && charAt != '\t') {
                return;
            } else {
                this.f37b++;
            }
        }
    }

    public final void b(char c2) throws IOException {
        if (a(c2)) {
            return;
        }
        a("Expected '" + c2 + "'");
        throw null;
    }
}
