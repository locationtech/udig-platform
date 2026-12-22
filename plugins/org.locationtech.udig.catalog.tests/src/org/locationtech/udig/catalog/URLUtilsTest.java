/**
 * uDig - User Friendly Desktop Internet GIS client
 * http://udig.refractions.net
 * (C) 2012, Refractions Research Inc.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Refractions BSD
 * License v1.0 (http://udig.refractions.net/files/bsd3-v10.html).
 */
package org.locationtech.udig.catalog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;

import org.apache.commons.lang.SystemUtils;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class URLUtilsTest {

    public static String SERVICE_COMPARISON_TEST_URL = "http://www.randomurl.com"; //$NON-NLS-1$

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    private File createFile(String path) throws IOException {
        File file = new File(temporaryFolder.getRoot().getCanonicalFile(), path);
        file.getParentFile().mkdirs();
        file.createNewFile();
        return file;
    }

    @Test
    public void testEquals() throws Exception {

        URL url1 = new URL("file:/C:/test/my test/my test.shp"); //$NON-NLS-1$
        URL url2 = new URL("file:/C:/test/my test/mytest.shp"); //$NON-NLS-1$
        URL url3 = new URL("file:/C:/test/mytest/mytest.shp"); //$NON-NLS-1$
        URL url4 = new URL("file:/C:/test/mytest/mytest.shp#mytest"); //$NON-NLS-1$
        URL url5 = new URL("file:/C:/test/my test/my test.shp#my%20test"); //$NON-NLS-1$
        URL url6 = new URL("file:/C:/test/my test/my test.shp#my test"); //$NON-NLS-1$

        assertEquals(true, URLUtils.urlEquals(url1, url1, true));
        assertEquals(false, URLUtils.urlEquals(url1, url2, true));
        assertEquals(false, URLUtils.urlEquals(url2, url3, true));

        assertEquals(true, URLUtils.urlEquals(url1, url5, true));
        assertEquals(true, URLUtils.urlEquals(url5, url1, true));
        assertEquals(false, URLUtils.urlEquals(url1, url5, false));
        assertEquals(false, URLUtils.urlEquals(url5, url1, false));

        assertEquals(true, URLUtils.urlEquals(url1, url6, true));
        assertEquals(true, URLUtils.urlEquals(url6, url1, true));
        assertEquals(false, URLUtils.urlEquals(url1, url6, false));
        assertEquals(false, URLUtils.urlEquals(url6, url1, false));

        assertEquals(true, URLUtils.urlEquals(url3, url4, true));
        assertEquals(true, URLUtils.urlEquals(url4, url3, true));
        assertEquals(false, URLUtils.urlEquals(url3, url4, false));
        assertEquals(false, URLUtils.urlEquals(url4, url3, false));
    }

    @Test
    public void testRelativePathOfFileNextToReference() throws Exception {
        File reference = createFile("foo/bork/dooda"); //$NON-NLS-1$
        URL url = createFile("foo/bork/BLEEP").toURI().toURL(); //$NON-NLS-1$
        assertEquals("file:/./BLEEP", URLUtils.toRelativePath(reference, url).toString()); //$NON-NLS-1$
    }

    @Test
    public void testRelativePathOfFileBelowReference() throws Exception {
        File reference = createFile("foo/bork/dooda"); //$NON-NLS-1$
        URL url = createFile("foo/bork/sub/bar").toURI().toURL(); //$NON-NLS-1$
        assertEquals("file:/./sub/bar", URLUtils.toRelativePath(reference, url).toString()); //$NON-NLS-1$
    }

    @Test
    public void testRelativePathOfReference() throws Exception {
        File reference = createFile("foo/bork/dooda"); //$NON-NLS-1$
        URL url = reference.toURI().toURL();
        assertEquals("file:/./dooda", URLUtils.toRelativePath(reference, url).toString()); //$NON-NLS-1$
    }

    @Test
    public void testRelativePathOfReferenceDirectory() throws Exception {
        File reference = createFile("foo/bork/dooda"); //$NON-NLS-1$
        URL url = reference.getParentFile().toURI().toURL();
        assertEquals("file:/./", URLUtils.toRelativePath(reference, url).toString()); //$NON-NLS-1$
    }

    @Test
    public void testNoRelativePathOutsideOfReferenceDirectory() throws Exception {
        File reference = createFile("foo/bork/dooda"); //$NON-NLS-1$
        URL url = createFile("foo/bar").toURI().toURL(); //$NON-NLS-1$
        assertSame(url, URLUtils.toRelativePath(reference, url));
    }

    @Test
    public void testNoRelativePathToDirectoryWithSamePrefix() throws Exception {
        File reference = createFile("foo/dooda"); //$NON-NLS-1$
        URL url = createFile("foobar/BLEEP").toURI().toURL(); //$NON-NLS-1$
        assertSame(url, URLUtils.toRelativePath(reference, url));
    }

    @Test
    public void testPathWithSharp() throws MalformedURLException {
        File reference = new File(System.getProperty("user.home")); //$NON-NLS-1$
        URL url = new URL("file:/foo/bar#hi"); //$NON-NLS-1$
        assertSame(url, URLUtils.toRelativePath(reference, url));
    }

    @Test
    public void testSameUrlRelativePathHttpURL() throws MalformedURLException {
        File reference = new File(System.getProperty("user.home")); //$NON-NLS-1$
        URL url = new URL("http://someurl.com"); //$NON-NLS-1$
        URL result = URLUtils.toRelativePath(reference, url);
        assertSame(url, result);
    }

    @Test
    public void testConstructRelativeURLOfExistingFile() throws Exception {
        File reference = createFile("foo/bork/dooda"); //$NON-NLS-1$
        File bar = createFile("foo/bar"); //$NON-NLS-1$
        File bleep = createFile("foo/bork/BLEEP"); //$NON-NLS-1$

        assertEquals(bar.toURI().toURL().toString(),
                URLUtils.constructURL(reference, "file:/../bar").toString()); //$NON-NLS-1$
        assertEquals(bleep.toURI().toURL().toString(),
                URLUtils.constructURL(reference, "file:/./BLEEP").toString()); //$NON-NLS-1$
        assertEquals(reference.getParentFile().toURI().toURL().toString(),
                URLUtils.constructURL(reference, "file:/./").toString()); //$NON-NLS-1$
    }

    @Test
    public void testConstructRelativeURLOfMissingFile() throws Exception {
        File root = temporaryFolder.getRoot().getCanonicalFile();
        File reference = createFile("foo/bork/dooda"); //$NON-NLS-1$

        assertEquals(new File(root, "foo/bar").toURI().toURL().toString(), //$NON-NLS-1$
                URLUtils.constructURL(reference, "file:/../bar").toString()); //$NON-NLS-1$
        assertEquals(new File(root, "foo/bork/BLEEP").toURI().toURL().toString(), //$NON-NLS-1$
                URLUtils.constructURL(reference, "file:/./BLEEP").toString()); //$NON-NLS-1$
    }

    @Test
    public void testRelativePathAndBack() throws Exception {
        File reference = createFile("foo/dooda"); //$NON-NLS-1$
        String[] paths = { "foo/BLEEP", "foo/sub/BLEEP", "foo/with space", "bar/BLEEP", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                "foobar/BLEEP" }; //$NON-NLS-1$
        for (String path : paths) {
            File file = createFile(path);
            URL relative = URLUtils.toRelativePath(reference, file.toURI().toURL());
            URL result = URLUtils.constructURL(reference, relative.toExternalForm());
            assertEquals(path, file, URLUtils.urlToFile(result));
        }
    }

    @Test
    public void testConstructUrl() throws MalformedURLException {
        File home = new File(System.getProperty("user.home")); //$NON-NLS-1$
        File reference = new File(new File(new File(home, "foo"), "bork"), "dooda"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        URL expected = new URL("http://someurl.com"); //$NON-NLS-1$
        assertEquals(expected.toString(),
                URLUtils.constructURL(reference, "http://someurl.com").toString()); //$NON-NLS-1$
    }

    @Test
    public void testConstructURLrelativePath() throws IOException {
        File home = new File(System.getProperty("user.home")); //$NON-NLS-1$
        File reference = new File(new File(new File(home, "foo"), "bork"), "dooda"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        File file = new File("."); //$NON-NLS-1$
        String path = file.getCanonicalPath().replace('\\', '/');
        URL expected = new URL("file:/" + path); //$NON-NLS-1$
        assertEquals(expected.toString(),
                URLUtils.constructURL(reference, "file:/" + path).toString()); //$NON-NLS-1$
    }

    @Test
    public void testConstructURL() throws Exception {
        Assume.assumeTrue(SystemUtils.IS_OS_WINDOWS);

        URL expected = new File("C:/foo/bar").toURI().toURL(); //$NON-NLS-1$
        File reference = new File("C:/foo/bork/dooda"); //$NON-NLS-1$

        expected = new File("C:/foo/bork").toURI().toURL(); //$NON-NLS-1$
        URL result = URLUtils.constructURL(reference, "file:/./"); //$NON-NLS-1$
        assertEquals(expected.toString(), result.toString());

        expected = new File("C:/foo/bork/BLEEP").toURI().toURL(); //$NON-NLS-1$
        result = URLUtils.constructURL(reference, "file:/BLEEP"); //$NON-NLS-1$
        assertEquals(expected.toString(), result.toString());

        expected = new URL("file:/C:/foo/bar#hi"); //$NON-NLS-1$
        result = URLUtils.constructURL(reference, "file:/C:/foo/bar#hi"); //$NON-NLS-1$
        assertEquals(expected.toString(), result.toString());

        expected = new URL("file:/D:/foo/bar#hi"); //$NON-NLS-1$
        result = URLUtils.constructURL(reference, "file:/D:/foo/bar#hi"); //$NON-NLS-1$
        assertEquals(expected.toString(), result.toString());
    }

    @Test
    public void testUrl2FileAndBackWithSpacesInPath() {
        File file = new File("Rahul/d a t a/uDigSampleData/bc_border.shp").getAbsoluteFile(); //$NON-NLS-1$
        URL result = URLUtils.fileToURL(file);
        File file2 = URLUtils.urlToFile(result);
        assertEquals(file, file2);
    }

    @Test
    public void testUrlEqualsWindows() throws MalformedURLException {
        Assume.assumeTrue(SystemUtils.IS_OS_WINDOWS);

        assertTrue(URLUtils.urlEquals(new URL("file://c:\\java/udig/"), //$NON-NLS-1$
                new URL("file:/C:\\java\\udig"), false)); //$NON-NLS-1$
        assertFalse(URLUtils.urlEquals(new URL("file://d:\\java/udig/"), //$NON-NLS-1$
                new URL("file:/C:\\java\\udig"), false)); //$NON-NLS-1$
        assertTrue(URLUtils.urlEquals(new URL("file:///C:/java/udig"), //$NON-NLS-1$
                new URL("file:/C:\\java\\udig"), false)); //$NON-NLS-1$
    }

    @Test
    public void testUrlEquals() throws Exception {
        assertTrue(URLUtils.urlEquals(new URL("file:///java/udig"), //$NON-NLS-1$
                new URL("file:/java/udig"), false)); //$NON-NLS-1$
        assertFalse(URLUtils.urlEquals(new URL("file:///Java/udig"), //$NON-NLS-1$
                null, false));
        assertFalse(URLUtils.urlEquals(new URL("file:///java/udig"), //$NON-NLS-1$
                new URL("file:/java/udig#ResourceName"), false)); //$NON-NLS-1$
        assertTrue(URLUtils.urlEquals(new URL("file:///java/udig"), //$NON-NLS-1$
                new URL("file:/java/udig#ResourceName"), true)); //$NON-NLS-1$
    }
}
