package xoom.frame;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** Checks the built APK. The build passes its path and that of its merged manifest. */
public class ApkTest {
    private static final String ANDROID = "http://schemas.android.com/apk/res/android";
    private static final int DEX_HEADER_SIZE = 0x70;
    private static final int DEX_CLASS_COUNT_OFFSET = 0x60;

    @Test
    public void checkBuildsTheApk() throws Exception {
        try (ZipFile apk = openApk()) {
            ZipEntry code = apk.getEntry("classes.dex");
            assertNotNull("The APK has no classes.dex", code);

            byte[] header = new byte[DEX_HEADER_SIZE];
            try (DataInputStream in = new DataInputStream(apk.getInputStream(code))) {
                in.readFully(header);
            }
            assertEquals("dex\n", new String(header, 0, 4, StandardCharsets.US_ASCII));
            int classes = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN).getInt(DEX_CLASS_COUNT_OFFSET);
            assertTrue("classes.dex has no classes", classes > 0);
        }
    }

    @Test
    public void supportsApi15() throws Exception {
        NodeList usesSdk = manifest().getElementsByTagName("uses-sdk");

        assertEquals(1, usesSdk.getLength());
        assertEquals("15", ((Element) usesSdk.item(0)).getAttributeNS(ANDROID, "minSdkVersion"));
    }

    // Only looks for the files: new Java versions may reject the SHA-1 that Android 4.0.4 needs.
    @Test
    public void hasV1Signature() throws Exception {
        try (ZipFile apk = openApk()) {
            assertNotNull("The APK has no META-INF/MANIFEST.MF", apk.getEntry("META-INF/MANIFEST.MF"));

            boolean signed = false;
            for (ZipEntry entry : Collections.list(apk.entries())) {
                String name = entry.getName();
                if (name.matches("META-INF/[^/]+\\.SF")) {
                    String signer = name.substring(0, name.length() - ".SF".length());
                    signed |= apk.getEntry(signer + ".RSA") != null
                            || apk.getEntry(signer + ".DSA") != null;
                }
            }
            assertTrue("No signature file in META-INF has its signature block", signed);
        }
    }

    private static ZipFile openApk() throws IOException {
        return new ZipFile(fileFrom("xoom.apk"));
    }

    private static Document manifest() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        return factory.newDocumentBuilder().parse(fileFrom("xoom.manifest"));
    }

    private static File fileFrom(String property) {
        String path = System.getProperty(property);
        assertNotNull("The build did not pass " + property, path);
        return new File(path);
    }
}
