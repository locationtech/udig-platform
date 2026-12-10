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
package org.locationtech.udig.project.internal.impl;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.awt.Dimension;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.geotools.geometry.jts.ReferencedEnvelope;
import org.junit.Test;
import org.locationtech.jts.geom.Envelope;
import org.locationtech.udig.catalog.tests.CatalogTests;
import org.locationtech.udig.project.internal.Layer;
import org.locationtech.udig.project.internal.Map;
import org.locationtech.udig.project.internal.render.ViewportModel;
import org.locationtech.udig.project.tests.support.MapTests;

/**
 * Tests {@link InitMapBoundsInterceptor}.
 */
public class InitMapBoundsInterceptorTest {

    /**
     * The first layer of a map sets the bounds of the viewport to the layer bounds.
     */
    @Test
    public void testFirstLayerSetsBounds() throws Exception {
        Map map = MapTests.createDefaultMap("initBoundsFirst", 4, true, new Dimension(500, 500)); //$NON-NLS-1$
        Layer layer = map.getLayersInternal().get(0);
        ViewportModel viewportModel = map.getViewportModelInternal();
        viewportModel.setBounds(1000, 1100, 1000, 1100);

        new InitMapBoundsInterceptor().run(layer);

        ReferencedEnvelope layerBounds = layer.getBounds(new NullProgressMonitor(),
                viewportModel.getCRS());
        ReferencedEnvelope bounds = viewportModel.getBounds();
        assertTrue(bounds + " does not contain the layer bounds " + layerBounds, //$NON-NLS-1$
                bounds.contains((Envelope) layerBounds));
    }

    /**
     * Adding another layer must not change the bounds the user is looking at.
     */
    @Test
    public void testFurtherLayerKeepsBounds() throws Exception {
        Map map = MapTests.createDefaultMap("initBoundsSecond", 4, true, new Dimension(500, 500)); //$NON-NLS-1$
        Layer second = map.getLayerFactory()
                .createLayer(CatalogTests.createGeoResource("initBoundsSecond2", 3, true)); //$NON-NLS-1$
        map.getLayersInternal().add(second);
        ViewportModel viewportModel = map.getViewportModelInternal();
        viewportModel.setBounds(1000, 1100, 1000, 1100);
        ReferencedEnvelope before = new ReferencedEnvelope(viewportModel.getBounds());

        new InitMapBoundsInterceptor().run(second);

        assertBoundsUnchanged(before, viewportModel.getBounds());
    }

    /**
     * A first layer without features has no bounds, so the bounds of the viewport stay as they
     * are.
     */
    @Test
    public void testLayerWithoutBoundsKeepsBounds() throws Exception {
        Map map = MapTests.createDefaultMap("initBoundsEmpty", 0, true, new Dimension(500, 500)); //$NON-NLS-1$
        Layer layer = map.getLayersInternal().get(0);
        ViewportModel viewportModel = map.getViewportModelInternal();
        viewportModel.setBounds(1000, 1100, 1000, 1100);
        ReferencedEnvelope before = new ReferencedEnvelope(viewportModel.getBounds());

        new InitMapBoundsInterceptor().run(layer);

        assertBoundsUnchanged(before, viewportModel.getBounds());
    }

    private static void assertBoundsUnchanged(ReferencedEnvelope expected,
            ReferencedEnvelope actual) {
        assertEquals(expected.getMinX(), actual.getMinX(), 0.000001);
        assertEquals(expected.getMaxX(), actual.getMaxX(), 0.000001);
        assertEquals(expected.getMinY(), actual.getMinY(), 0.000001);
        assertEquals(expected.getMaxY(), actual.getMaxY(), 0.000001);
    }
}
