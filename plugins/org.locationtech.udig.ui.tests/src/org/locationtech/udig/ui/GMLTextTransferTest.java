/**
 * uDig - User Friendly Desktop Internet GIS client
 * http://udig.refractions.net
 * (C) 2022, Refractions Research Inc.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Refractions BSD
 * License v1.0 (http://udig.refractions.net/files/bsd3-v10.html).
 */
package org.locationtech.udig.ui;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.dnd.TransferData;
import org.eclipse.swt.widgets.Display;
import org.junit.Before;
import org.junit.Test;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.udig.internal.ui.FeatureTextTransfer;
import org.locationtech.udig.internal.ui.FilterTextTransfer;
import org.locationtech.udig.internal.ui.TransferStrategy;
import org.locationtech.udig.ui.tests.support.UDIGTestUtil;
import org.opengis.feature.simple.SimpleFeature;
import org.opengis.filter.Filter;
import org.opengis.geometry.BoundingBox;

/**
 * Encodes features and filters as GML text and parses them back with the GML strategies of
 * {@link FeatureTextTransfer} and {@link FilterTextTransfer}. Parsing uses a namespace aware SAX
 * parser.
 */
public class GMLTextTransferTest {

    private SimpleFeature feature;

    @Before
    public void setUp() throws Exception {
        feature = UDIGTestUtil.createDefaultTestFeatures("test", 1)[0]; //$NON-NLS-1$
    }

    @Test
    public void testFeatureGMLRoundTrip() throws Exception {
        TransferStrategy strategy = FeatureTextTransfer.getInstance().getDefaultStrategy();
        TransferData data = textTransferData();

        strategy.javaToNative(feature, data);
        assertTrue("feature was not encoded as GML", textOf(data).contains("gml:")); //$NON-NLS-1$ //$NON-NLS-2$

        assertSameGeometry(strategy.nativeToJava(data));
    }

    /**
     * GML that was copied as plain text (e.g. from a text editor) must be readable as a feature.
     */
    @Test
    public void testFeatureFromPlainGMLText() throws Exception {
        TransferStrategy strategy = FeatureTextTransfer.getInstance().getDefaultStrategy();
        TransferData encoded = textTransferData();
        strategy.javaToNative(feature, encoded);
        String gml = textOf(encoded);

        TransferData plainText = textTransferData();
        TextTransfer.getInstance().javaToNative(gml, plainText);

        assertSameGeometry(strategy.nativeToJava(plainText));
    }

    /**
     * An OGC filter document copied as text must be readable as a filter.
     */
    @Test
    public void testFilterFromPlainGMLText() throws Exception {
        BoundingBox bounds = feature.getBounds();
        String geomName = feature.getFeatureType().getGeometryDescriptor().getLocalName();
        String filterXml = "<ogc:Filter xmlns:ogc=\"http://www.opengis.net/ogc\" xmlns:gml=\"http://www.opengis.net/gml\">" //$NON-NLS-1$
                + "<ogc:BBOX><ogc:PropertyName>" + geomName + "</ogc:PropertyName>" //$NON-NLS-1$ //$NON-NLS-2$
                + "<gml:Box><gml:coordinates>" + bounds.getMinX() + "," + bounds.getMinY() //$NON-NLS-1$ //$NON-NLS-2$
                + " " + bounds.getMaxX() + "," + bounds.getMaxY() + "</gml:coordinates></gml:Box>" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + "</ogc:BBOX></ogc:Filter>"; //$NON-NLS-1$

        TransferData data = textTransferData();
        TextTransfer.getInstance().javaToNative(filterXml, data);

        TransferStrategy strategy = FilterTextTransfer.getInstance().getDefaultStrategy();
        Object contents = strategy.nativeToJava(data);
        assertNotNull("no filter parsed from GML text", contents); //$NON-NLS-1$
        assertTrue("expected a Filter but was " + contents.getClass(), //$NON-NLS-1$
                contents instanceof Filter);
        Filter parsed = (Filter) contents;
        assertNotSame("parsed filter must not be INCLUDE", Filter.INCLUDE, parsed); //$NON-NLS-1$
        assertTrue("parsed filter " + parsed + " does not match the feature", //$NON-NLS-1$ //$NON-NLS-2$
                parsed.evaluate(feature));
    }

    /**
     * Through the clipboard the text transfers hand out the GML text unparsed (see
     * {@link AbstractTextStrategizedTransfer#nativeToJava(TransferData)}).
     */
    @Test
    public void testClipboardDeliversGMLText() throws Exception {
        Display display = Display.getCurrent() != null ? Display.getCurrent()
                : Display.getDefault();
        Clipboard clipboard = new Clipboard(display);
        try {
            clipboard.setContents(new Object[] { feature },
                    new Transfer[] { FeatureTextTransfer.getInstance() });
            Object contents = clipboard.getContents(FeatureTextTransfer.getInstance());
            assertTrue("expected GML text but was " + contents, //$NON-NLS-1$
                    contents instanceof String && ((String) contents).contains("gml:")); //$NON-NLS-1$
        } finally {
            clipboard.dispose();
        }
    }

    private static TransferData textTransferData() {
        return TextTransfer.getInstance().getSupportedTypes()[0];
    }

    private static String textOf(TransferData data) {
        Object text = TextTransfer.getInstance().nativeToJava(data);
        assertNotNull("no text in transfer data", text); //$NON-NLS-1$
        return (String) text;
    }

    private void assertSameGeometry(Object contents) {
        assertNotNull("no feature parsed from GML text", contents); //$NON-NLS-1$
        assertTrue("expected a SimpleFeature but was " + contents.getClass(), //$NON-NLS-1$
                contents instanceof SimpleFeature);
        Geometry expected = (Geometry) feature.getDefaultGeometry();
        Geometry actual = (Geometry) ((SimpleFeature) contents).getDefaultGeometry();
        assertNotNull("parsed feature has no geometry", actual); //$NON-NLS-1$
        assertTrue("expected " + expected + " but was " + actual, expected.equalsExact(actual)); //$NON-NLS-1$ //$NON-NLS-2$
    }
}
