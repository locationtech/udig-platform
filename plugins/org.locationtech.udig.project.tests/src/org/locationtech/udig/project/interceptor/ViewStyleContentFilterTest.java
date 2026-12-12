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
package org.locationtech.udig.project.interceptor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.net.URLEncoder;

import org.eclipse.ui.XMLMemento;
import org.geotools.data.Query;
import org.geotools.factory.CommonFactoryFinder;
import org.geotools.util.factory.GeoTools;
import org.junit.Test;
import org.locationtech.udig.project.StyleContent;
import org.locationtech.udig.project.internal.interceptor.CacheInterceptor;
import org.locationtech.udig.project.internal.interceptor.ShowViewInterceptor;
import org.opengis.filter.Filter;
import org.opengis.filter.FilterFactory;
import org.opengis.filter.spatial.BBOX;
import org.opengis.geometry.BoundingBox;

/**
 * Loads queries with filters given as OGC filter documents through the style content of
 * {@link CacheInterceptor} and {@link ShowViewInterceptor}. Loading parses the filter with a
 * namespace aware SAX parser; on a parse error the style content silently falls back to
 * {@link Filter#INCLUDE}, so these tests check the parsed filter.
 */
public class ViewStyleContentFilterTest {

    private static final String COMPARISON_FILTER = "<ogc:Filter xmlns:ogc=\"http://www.opengis.net/ogc\">" //$NON-NLS-1$
            + "<ogc:PropertyIsEqualTo><ogc:PropertyName>name</ogc:PropertyName>" //$NON-NLS-1$
            + "<ogc:Literal>udig</ogc:Literal></ogc:PropertyIsEqualTo></ogc:Filter>"; //$NON-NLS-1$

    private static final String BBOX_FILTER = "<ogc:Filter xmlns:ogc=\"http://www.opengis.net/ogc\" xmlns:gml=\"http://www.opengis.net/gml\">" //$NON-NLS-1$
            + "<ogc:BBOX><ogc:PropertyName>geom</ogc:PropertyName>" //$NON-NLS-1$
            + "<gml:Box><gml:coordinates>10,20 30,40</gml:coordinates></gml:Box>" //$NON-NLS-1$
            + "</ogc:BBOX></ogc:Filter>"; //$NON-NLS-1$

    private final FilterFactory ff = CommonFactoryFinder
            .getFilterFactory(GeoTools.getDefaultHints());

    @Test
    public void testCacheInterceptorComparisonFilter() throws Exception {
        assertComparisonFilter(load(new CacheInterceptor.ViewStyleContent(), COMPARISON_FILTER));
    }

    @Test
    public void testCacheInterceptorBBoxFilter() throws Exception {
        assertBBoxFilter(load(new CacheInterceptor.ViewStyleContent(), BBOX_FILTER));
    }

    @Test
    public void testShowViewInterceptorComparisonFilter() throws Exception {
        assertComparisonFilter(load(new ShowViewInterceptor.ViewStyleContent(), COMPARISON_FILTER));
    }

    @Test
    public void testShowViewInterceptorBBoxFilter() throws Exception {
        assertBBoxFilter(load(new ShowViewInterceptor.ViewStyleContent(), BBOX_FILTER));
    }

    private Filter load(StyleContent content, String filterXml) throws Exception {
        XMLMemento memento = XMLMemento.createWriteRoot("root"); //$NON-NLS-1$
        // the style contents store the filter URL encoded as text data
        memento.putTextData(URLEncoder.encode(filterXml, "UTF-8")); //$NON-NLS-1$

        Query loaded = (Query) content.load(memento);
        assertNotNull(loaded);
        return loaded.getFilter();
    }

    private void assertComparisonFilter(Filter filter) {
        assertEquals(ff.equals(ff.property("name"), ff.literal("udig")), filter); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private void assertBBoxFilter(Filter filter) {
        assertTrue("expected a BBOX filter but was " + filter, filter instanceof BBOX); //$NON-NLS-1$
        BoundingBox bounds = ((BBOX) filter).getBounds();
        assertEquals(10, bounds.getMinX(), 0);
        assertEquals(20, bounds.getMinY(), 0);
        assertEquals(30, bounds.getMaxX(), 0);
        assertEquals(40, bounds.getMaxY(), 0);
    }
}
