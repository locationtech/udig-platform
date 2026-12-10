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
import static org.junit.Assert.assertNotSame;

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

/**
 * Saves and loads queries with real filters through the style content of
 * {@link CacheInterceptor} and {@link ShowViewInterceptor}. Loading parses the filter from GML
 * text; on a parse error the style content silently returns {@link Filter#INCLUDE}, so these tests
 * check that the filter survives the round trip.
 */
public class ViewStyleContentFilterTest {

    private final FilterFactory ff = CommonFactoryFinder
            .getFilterFactory(GeoTools.getDefaultHints());

    @Test
    public void testCacheInterceptorComparisonFilter() throws Exception {
        assertRoundTrip(new CacheInterceptor.ViewStyleContent(), comparisonFilter());
    }

    @Test
    public void testCacheInterceptorBBoxFilter() throws Exception {
        assertRoundTrip(new CacheInterceptor.ViewStyleContent(), bboxFilter());
    }

    @Test
    public void testShowViewInterceptorComparisonFilter() throws Exception {
        assertRoundTrip(new ShowViewInterceptor.ViewStyleContent(), comparisonFilter());
    }

    @Test
    public void testShowViewInterceptorBBoxFilter() throws Exception {
        assertRoundTrip(new ShowViewInterceptor.ViewStyleContent(), bboxFilter());
    }

    private Filter comparisonFilter() {
        return ff.equals(ff.property("name"), ff.literal("udig")); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private Filter bboxFilter() {
        return ff.bbox("geom", 10, 20, 30, 40, null); //$NON-NLS-1$
    }

    private void assertRoundTrip(StyleContent content, Filter filter) {
        XMLMemento memento = XMLMemento.createWriteRoot("root"); //$NON-NLS-1$
        content.save(memento, new Query("Feature", filter)); //$NON-NLS-1$

        Query loaded = (Query) content.load(memento);

        assertNotNull(loaded);
        assertNotSame("GML filter could not be parsed", Filter.INCLUDE, loaded.getFilter()); //$NON-NLS-1$
        assertEquals(filter, loaded.getFilter());
    }
}
