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
import static org.junit.Assert.assertTrue;

import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.widgets.Display;
import org.geotools.factory.CommonFactoryFinder;
import org.geotools.util.factory.GeoTools;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.udig.internal.ui.FeatureTextTransfer;
import org.locationtech.udig.internal.ui.FilterTextTransfer;
import org.locationtech.udig.ui.tests.support.UDIGTestUtil;
import org.opengis.feature.simple.SimpleFeature;
import org.opengis.filter.Filter;
import org.opengis.filter.FilterFactory;
import org.opengis.geometry.BoundingBox;

/**
 * Round trips features and filters as GML through the system clipboard using the text transfers.
 * This covers parsing GML from a text transfer (copy/paste of GML text), which is done with a
 * namespace aware SAX parser.
 */
public class GMLTextTransferTest {

    private Clipboard clipboard;

    private SimpleFeature feature;

    @Before
    public void setUp() throws Exception {
        Display display = Display.getCurrent() != null ? Display.getCurrent()
                : Display.getDefault();
        clipboard = new Clipboard(display);
        feature = UDIGTestUtil.createDefaultTestFeatures("test", 1)[0]; //$NON-NLS-1$
    }

    @After
    public void tearDown() {
        if (clipboard != null) {
            clipboard.dispose();
        }
    }

    @Test
    public void testFeatureGMLRoundTrip() throws Exception {
        clipboard.setContents(new Object[] { feature },
                new Transfer[] { FeatureTextTransfer.getInstance() });

        String text = (String) clipboard.getContents(TextTransfer.getInstance());
        assertNotNull("feature was not written to the clipboard as text", text); //$NON-NLS-1$
        assertTrue("clipboard text is not GML: " + text, text.contains("gml:")); //$NON-NLS-1$ //$NON-NLS-2$

        assertSameGeometry(clipboard.getContents(FeatureTextTransfer.getInstance()));
    }

    /**
     * GML that was put on the clipboard as plain text (e.g. copied from a text editor) must be
     * readable as a feature.
     */
    @Test
    public void testFeatureFromPlainGMLText() throws Exception {
        clipboard.setContents(new Object[] { feature },
                new Transfer[] { FeatureTextTransfer.getInstance() });
        String gml = (String) clipboard.getContents(TextTransfer.getInstance());

        clipboard.clearContents();
        clipboard.setContents(new Object[] { gml }, new Transfer[] { TextTransfer.getInstance() });

        assertSameGeometry(clipboard.getContents(FeatureTextTransfer.getInstance()));
    }

    @Test
    public void testFilterGMLRoundTrip() throws Exception {
        FilterFactory factory = CommonFactoryFinder.getFilterFactory(GeoTools.getDefaultHints());
        BoundingBox bounds = feature.getBounds();
        String geomName = feature.getFeatureType().getGeometryDescriptor().getLocalName();
        Filter filter = factory.bbox(geomName, bounds.getMinX(), bounds.getMinY(),
                bounds.getMaxX(), bounds.getMaxY(), null);

        clipboard.setContents(new Object[] { filter },
                new Transfer[] { FilterTextTransfer.getInstance() });

        Object contents = clipboard.getContents(FilterTextTransfer.getInstance());
        assertNotNull("no filter parsed from GML text", contents); //$NON-NLS-1$
        assertTrue("expected a Filter but was " + contents.getClass(), //$NON-NLS-1$
                contents instanceof Filter);
        Filter parsed = (Filter) contents;
        assertTrue("parsed filter must not be INCLUDE", parsed != Filter.INCLUDE); //$NON-NLS-1$
        assertTrue("parsed filter " + parsed + " does not match the feature", //$NON-NLS-1$ //$NON-NLS-2$
                parsed.evaluate(feature));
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
