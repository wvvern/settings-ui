package dev.settingsui.internal.text;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JsonObjectTest {
    @Test
    void valuesStayAsTheyAreWritten() {
        String text = (char) 0xFEFF + " { \"a\" : 1.500, \"b\":{ \"x\": [1, {\"y\": null}] },\"c\\u0041\": \"t\\n\\\"}\" , \"d\": []} \n";
        Map<String, String> values = JsonObject.read(text);
        assertEquals("{a=1.500, b={ \"x\": [1, {\"y\": null}] }, cA=\"t\\n\\\"}\", d=[]}", values.toString());
        assertEquals("t\n\"}", JsonObject.string(values.get("cA")));
        assertNull(JsonObject.string(values.get("a")));
        assertNull(JsonObject.string(null));
        assertEquals(values, JsonObject.read(JsonObject.write(values)));
        assertEquals("{}", JsonObject.read("{}").toString());
    }

    @Test
    void anyTextCanBeAString() {
        String text = "\u0001\t\"\\/ \u00e4\u4e2d";
        assertEquals(text, JsonObject.string(JsonObject.quote(text)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "[]", "{", "{\"a\"}", "{\"a\":}", "{\"a\":1,}", "{\"a\":01}",
            "{\"a\":1} x", "{\"a\":\"b}", "{\"a\":[1}", "{a:1}", "{\"a\":\"\\x\"}", "{\"a\":\"\\u+041\"}"})
    void brokenTextIsRefused(String text) {
        assertThrows(IllegalArgumentException.class, () -> JsonObject.read(text));
    }
}
