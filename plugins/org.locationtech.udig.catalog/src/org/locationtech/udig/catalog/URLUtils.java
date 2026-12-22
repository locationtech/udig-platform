/**
 * uDig - User Friendly Desktop Internet GIS client
 * http://udig.refractions.net
 * (C) 2004-2011, Refractions Research Inc.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Refractions BSD
 * License v1.0 (http://udig.refractions.net/files/bsd3-v10.html).
 */
package org.locationtech.udig.catalog;

import java.io.File;
import java.io.FilenameFilter;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.file.Path;

import org.locationtech.udig.core.internal.CorePlugin;

/**
 * Utilities for dealing with the catalog's use of URLs as identifiers
 *
 * @author Jesse
 * @since 1.1.0
 * @version 1.2
 */
public class URLUtils {

    /**
     * Primarily for testing the comparison of URLS. it is not a simple thing because different
     * platforms can sometimes create ones with a dangling / or with / vs \ some times file:/// or
     * file:/.
     *
     * @param url1 first URL to compare
     * @param url2 second URL
     * @param stripRef if the reference should be ignored. For example searching for the IService of
     *        a IGeoResource. The Service ID would not have a reference but the IGeoResource would
     *        so ignore the reference in this case.
     * @return true if they refer to the same resource.
     */
    public static boolean urlEquals(URL url1, URL url2, boolean stripRef) {
        if (url1 == null) {
            if (url2 == null)
                return true;
            return false;
        }
        if (url2 == null) {
            return false;
        }
        boolean sameProtocol = url2.getProtocol().equalsIgnoreCase(url1.getProtocol());

        if ("file".equals(url2.getProtocol()) && "file".equals(url1.getProtocol())) { //$NON-NLS-1$ //$NON-NLS-2$
            // take into account file links on linux and osx
            File file1 = urlToFile(url1);
            File file2 = urlToFile(url2);
            try {
                if (file1 != null && file2 != null) {
                    String path1 = file1.getCanonicalPath();
                    path1 = path1.replaceAll("\\\\", "/"); //$NON-NLS-1$ //$NON-NLS-2$
                    if (file1.isDirectory() && !path1.endsWith("/")) { //$NON-NLS-1$
                        path1 = path1 + "/"; //$NON-NLS-1$
                    }
                    String path2 = file2.getCanonicalPath();
                    path2 = path2.replaceAll("\\\\", "/"); //$NON-NLS-1$ //$NON-NLS-2$
                    if (file2.isDirectory() && !path2.endsWith("/")) { //$NON-NLS-1$
                        path2 = path2 + "/"; //$NON-NLS-1$
                    }
                    if (stripRef) {
                        if (url1.getRef() != null) {
                            // path1 = path1.substring(0, path1.length() - url1.getRef().length() -
                            // 1);
                            path1 = path1.substring(0,
                                    path1.length() - decodeReference(url1.getRef()).length() - 1);
                        }
                        if (url2.getRef() != null) {
                            // path2 = path2.substring(0, path2.length() - url2.getRef().length() -
                            // 1);
                            path2 = path2.substring(0,
                                    path2.length() - decodeReference(url2.getRef()).length() - 1);
                        }
                    }
                    return path1.equals(path2);
                }
            } catch (IOException e) {
                CatalogPlugin.log("Unable to compare file URLS " + file1 + " and " + file2 //$NON-NLS-1$ //$NON-NLS-2$
                        + " files because of an exception.", e); //$NON-NLS-1$
            }

        }

        boolean sameHost = ((url2.getHost() == null || "".equals(url2.getHost())) //$NON-NLS-1$
                || (url2.getHost() != null && url2.getHost().equalsIgnoreCase(url1.getHost())));
        boolean samePath = ((url2.getPath() == null || "".equals(url2.getPath())) //$NON-NLS-1$
                || (url2.getPath() != null && url2.getPath().equalsIgnoreCase(url1.getPath())));
        boolean sameQuery = ((url2.getQuery() == null || "".equals(url2.getQuery())) //$NON-NLS-1$
                || (url2.getQuery() != null && url2.getQuery().equalsIgnoreCase(url1.getQuery())));
        boolean sameAuthority = ((url2.getAuthority() == null || "".equals(url2.getAuthority())) //$NON-NLS-1$
                || (url2.getAuthority() != null
                        && url2.getAuthority().equalsIgnoreCase(url1.getAuthority())));
        boolean sameRef = !stripRef && ((url2.getRef() == null || "".equals(url2.getRef())) //$NON-NLS-1$
                || (url2.getRef() != null && url2.getRef().equalsIgnoreCase(url1.getRef())));
        if (sameProtocol && sameHost && samePath && sameQuery && sameAuthority && sameRef)
            return true;

        String string1 = URLUtils.urlToString(url1, stripRef).replace("%20", " ").toLowerCase(); //$NON-NLS-1$ //$NON-NLS-2$
        String string2 = URLUtils.urlToString(url2, stripRef).replace("%20", " ").toLowerCase(); //$NON-NLS-1$ //$NON-NLS-2$
        if (stripRef)
            return string1.startsWith(string2) || string2.startsWith(string1);
        return string1.equalsIgnoreCase(string2);
    }

    /**
     * Provides a standard way of converting to string.
     * <p>
     * Perform as much cleaning on the provided URL as we can figure out (example: change all the
     * windows backslashes to forward slashes).
     *
     * @param url Convert this URL to a clean string representation
     * @param ignoreRef ignore the reference in the string.
     * @return the URL in string form. Always uses / and file:/. (rather than file:///).
     */
    public static String urlToString(URL url, boolean ignoreRef) {
        String string = url.toExternalForm();
        if (ignoreRef) {
            if (string.contains("#")) //$NON-NLS-1$
                string = string.substring(0, string.lastIndexOf('#'));
        }
        // deal with with C:\foo\bar to C:/foo/bar
        string = string.replaceAll("\\\\", "/"); //$NON-NLS-1$//$NON-NLS-2$
        if (string.endsWith("/")) //$NON-NLS-1$
            string = string.substring(0, string.length() - 1);

        // deal with ///C:/foo/bar to /C:/foo/bar
        // 1) file:/C:/foo/bar absolute, not really correct
        // 2) file://C:/foo/bar absolute, not really correct
        // 3) file:///C:/foo/bar absolute, and correct
        // 4) file:///Users/Jesse absolute mac or linux
        // 5) file:/Jesse relative path
        // 6) file://Jesse relative? 90% of the time
        // 7) file:foo relative to base URL
        if (string.startsWith("file:")) //$NON-NLS-1$
            string = string.replaceAll("/+", "/"); //$NON-NLS-1$ //$NON-NLS-2$

        return string;
    }

    /**
     * Converts the URL to a URL indicating the relative path from the reference file to the
     * location indicated by the destination URL. The path is relative only if the destination is
     * located in the directory of the reference or below; otherwise the destination URL will be
     * returned unchanged.
     * <p>
     * Examples:
     * <ul>
     * <li>reference = c:\foo\bar (a file), destination = file:/c:/foo/data/roads.shp, return =
     * file:/./data/roads.shp</li>
     * <li>reference = c:\foo\bar (a file), destination = file:/c:/booger/data, return =
     * file:/c:/booger/data</li>
     * <li>reference = c:\foo\bar (a file), destination = file:/d:/booger/data, return =
     * file:/d:/booger/data</li>
     * <li>reference = c:\foo\bar (a file), destination = http://booger.com/data, return =
     * http://booger.com/data</li>
     * </ul>
     *
     * @param reference the "from" file/directory. The file/directory that the relative path will
     *        start at. It MUST exist
     * @param destination the URL to transform to a relative path.
     * @return the relative path from reference to destination
     */
    public static URL toRelativePath(File reference, URL destination) {

        if (!destination.getProtocol().equalsIgnoreCase("file") //$NON-NLS-1$
                || destination.getQuery() != null || destination.getRef() != null)
            return destination;

        try {

            File destinationFile = urlToFile(destination).getAbsoluteFile();
            File destDir;
            if (destinationFile.isFile()) {
                destDir = destinationFile.getParentFile();
            } else {
                destDir = destinationFile;
            }

            File absReference = reference.getAbsoluteFile();
            if (absReference.isFile()) {
                absReference = absReference.getParentFile().getAbsoluteFile();
            }

            if (destDir.equals(absReference)) {
                if (destinationFile.isFile()) {
                    return new URL("file:/./" + destinationFile.getName()); //$NON-NLS-1$
                } else {
                    return new URL("file:/./"); //$NON-NLS-1$
                }
            }

            // compare the names of the path, not the text: /foobar is not below /foo
            Path referencePath = absReference.toPath();
            Path destinationPath = destinationFile.toPath();
            if (!destinationPath.startsWith(referencePath)) {
                return destination;
            }
            String frag = referencePath.relativize(destinationPath).toString();
            return new URL("file:/./" + frag.replace('\\', '/')); //$NON-NLS-1$
        } catch (Exception e) {
            return destination;
        }
    }

    /**
     * Creates a URL from the string. If the String is a relative URL (and is a file) the returned
     * URL will be resolved to the Absolute path with respect to the reference parameter.
     * <p>
     * <ul>
     * <li>reference = c:\foo\bar
     * <p>
     * destination = file:/..\..\booger\data
     * </p>
     * <p>
     * return = file:/c:\booger\data
     * <p>
     * </li>
     * </ul>
     * </p>
     *
     * @param base the base of any relative path. <b>MUST BE A FILE</b>
     * @param urlSpec the URL in string form.
     * @return the URL created from the string
     */
    public static URL constructURL(File base, String urlSpec) throws MalformedURLException {
        URL url = new URL(null, urlSpec, CorePlugin.RELAXED_HANDLER);
        if (!urlSpec.startsWith("file:/") || urlSpec.contains("?") //$NON-NLS-1$ //$NON-NLS-2$
                || urlSpec.contains("#")) { //$NON-NLS-1$
            return url;
        }
        File file = urlToFile(url);
        if (file.exists()) {
            try {
                if (file.getCanonicalPath().equals(file.getPath())) {
                    // explicit (non relative) URL
                    return url;
                }
            } catch (IOException e) {
                // won't work so lets continue on and try to resolve the file.
            }
        }

        String substring = urlSpec.substring(5);
        if (substring.startsWith("//")) { //$NON-NLS-1$
            // skip leading / indicating a root folder?
            // substring = substring.substring(2);
            return url;
        }
        try {
            // check if it is a relative path
            File tmp = new File(base.getParentFile(), file.getPath());
            if (substring.matches("/\\.\\.?(/.*)?")) { //$NON-NLS-1$
                // starts with /. or /.. and is relative, even if the file does not exist
                return tmp.getCanonicalFile().toURI().toURL();
            }
            // File tmp = new File(base.getParentFile(), substring);
            if (tmp.exists()) {
                File absoluteFile = tmp.getCanonicalFile();
                URL url2 = absoluteFile.toURI().toURL();
                return url2;
            }
            // what did the author do here?
            if (substring.charAt(0) == base.getCanonicalPath().charAt(0)) {
                return url;
            }
        } catch (IOException e1) {
            return url;
        }

        file = new File(base.getParentFile(), substring);
        try {

            File canonicalFile = file.getCanonicalFile();
            return canonicalFile.toURI().toURL();
            // return new URL("file:" + canonicalFile);
        } catch (IOException e) {
            return url;
        }
    }

    /**
     * Decodes the reference part of the URL
     *
     * @param urlRef
     * @return
     */
    private static String decodeReference(String urlRef) {
        String string = urlRef;
        try {
            string = URLDecoder.decode(urlRef, "UTF-8"); //$NON-NLS-1$
        } catch (UnsupportedEncodingException e) {
            // Shouldn't happen
        }
        string = string.replace("%20", " "); //$NON-NLS-1$ //$NON-NLS-2$
        return string;
    }

    /**
     * Takes a URL and converts it to a File. The attempts to deal with Windows UNC format specific
     * problems, specifically files located on network shares and different drives. If the
     * URL.getAuthority() returns null or is empty, then only the url's path property is used to
     * construct the file. Otherwise, the authority is prefixed before the path. It is assumed that
     * url.getProtocol returns "file". Authority is the drive or network share the file is located
     * on. Such as "C:", "E:", "\\fooServer"
     *
     * @param url Indicate the location of a file on disk, should use the "file" protocol
     * @return File for the provided URL, or null if the URL was for another protocol like "http"
     */
    public static File urlToFile(URL url) {
        if (!"file".equalsIgnoreCase(url.getProtocol())) { //$NON-NLS-1$
            return null;
        }
        String string = url.toExternalForm();

        try {
            string = URLDecoder.decode(string, "UTF-8"); //$NON-NLS-1$
        } catch (UnsupportedEncodingException e) {
            // Shouldn't happen
        }

        String path2, path3;
        String simplePrefix = "file:/"; //$NON-NLS-1$
        String standardPrefix = simplePrefix + "/"; //$NON-NLS-1$

        if (string.startsWith(standardPrefix)) {
            path2 = string.substring(standardPrefix.length());
            path3 = path2.replace("%20", " "); //$NON-NLS-1$ //$NON-NLS-2$
        } else if (string.startsWith(simplePrefix)) {
            path2 = string.substring(simplePrefix.length() - 1);
            path3 = path2.replace("%20", " "); //$NON-NLS-1$ //$NON-NLS-2$
        } else {
            String auth = url.getAuthority();
            path2 = url.getPath().replace("%20", " "); //$NON-NLS-1$ //$NON-NLS-2$
            if (auth != null && !auth.equals("")) { //$NON-NLS-1$
                path3 = "//" + auth + path2; //$NON-NLS-1$
            } else {
                path3 = path2;
            }
        }
        return new File(path3);
    }

    public static URL fileToURL(File file) {
        try {
            return file.toURI().toURL();
        } catch (MalformedURLException e) {
            try {
                return file.toURI().toURL();
            } catch (MalformedURLException e1) {
                try {
                    return new URL("file:/" + file.getCanonicalPath().replace('\\', '/')); //$NON-NLS-1$
                } catch (MalformedURLException e2) {
                    return null;
                } catch (IOException e2) {
                    return null;
                }
            }
        }
    }

    /**
     * Produce a clean filename given a resource typeName.
     * <p>
     * This method will replace all non alpha numeric characters with "_".
     * <p>
     * Example:<code>String filename = URLUtils.cleanFilename("topp:tasmania_citities");</code>
     *
     * @param typeName
     * @return
     */
    public static String cleanFilename(String typeName) {
        StringBuffer fix = new StringBuffer(typeName);
        for (int i = 0; i < fix.length(); i++) {
            char c = fix.charAt(i);
            if (!Character.isLetterOrDigit(c)) {
                fix.setCharAt(i, '_');
            }
        }
        return fix.toString();
    }

    /**
     * Finds the other files with the same base name as the baseFile but with the
     * optionalExtensions. The case of the extensions are ignored.
     *
     * @param baseFile the baseFile
     * @param optionalExtensions all the options
     * @return Array of found files; or null if we have no luck
     */
    public static File[] findRelatedFiles(File baseFile, final String... optionalExtensions) {
        int index = baseFile.getName().indexOf('.');
        final String base;
        if (index > 0) {
            base = baseFile.getName().substring(0, index);
        } else {
            base = baseFile.getName();
        }
        File files[] = baseFile.getParentFile().listFiles(new FilenameFilter() {

            @Override
            public boolean accept(File dir, String name) {
                String lower = name.toLowerCase();
                if (name.startsWith(base)) {
                    for (String string : optionalExtensions) {
                        String ext = string.toLowerCase();
                        if (lower.endsWith(ext) && lower.equalsIgnoreCase(base + ext)) {
                            return true;
                        }
                    }
                }
                return false;
            }

        });
        if (files == null) {
            // Returns <code>null</code> if this abstract pathname
            // does not denote a directory, or if an I/O error occurs.
            return new File[0]; // no files for you!
        }
        return files;
    }
}
