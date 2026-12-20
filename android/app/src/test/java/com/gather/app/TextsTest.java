package com.gather.app;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilderFactory;

/** A text missing in French, or with another number of parameters, would crash the app only in that language. */
public class TextsTest {
    private static Map<String, String> parameters(String folder) throws Exception {
        Map<String, String> found = new TreeMap<>();
        NodeList all = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new File("src/main/res/" + folder + "/strings.xml")).getDocumentElement().getElementsByTagName("string");
        for (int i = 0; i < all.getLength(); i++) {
            Element e = (Element) all.item(i);
            if (e.getAttribute("translatable").equals("false")) {
                continue;
            }
            Matcher m = Pattern.compile("%\\d\\$[^a-z]*[a-z]").matcher(e.getTextContent());
            StringBuilder p = new StringBuilder();
            while (m.find()) {
                p.append(m.group()).append(' ');
            }
            char[] sorted = p.toString().toCharArray();
            java.util.Arrays.sort(sorted);
            found.put(e.getAttribute("name"), new String(sorted));
        }
        return found;
    }

    @Test
    public void frenchAndEnglishHaveTheSameTextsAndParameters() throws Exception {
        assertEquals(parameters("values"), parameters("values-fr"));
    }
}
