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
package org.locationtech.udig.project.internal.render.impl;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.awt.Dimension;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.geotools.geometry.jts.ReferencedEnvelope;
import org.geotools.referencing.CRS;
import org.geotools.referencing.crs.DefaultEngineeringCRS;
import org.junit.Test;
import org.locationtech.jts.geom.Envelope;
import org.locationtech.udig.project.ILayer;
import org.locationtech.udig.project.internal.Map;
import org.locationtech.udig.project.internal.ProjectFactory;
import org.locationtech.udig.project.internal.ProjectPlugin;
import org.locationtech.udig.project.internal.render.RenderPackage;
import org.locationtech.udig.project.internal.render.ViewportModel;
import org.locationtech.udig.project.render.ViewportModelEvent;
import org.locationtech.udig.project.render.ViewportModelEvent.EventType;
import org.locationtech.udig.project.render.displayAdapter.MapDisplayEvent;
import org.locationtech.udig.project.tests.support.MapTests;

/**
 * Tests how {@link ViewportModelImpl} provides and changes its bounds.
 */
public class ViewportModelBoundsTest {

    private static final double ACCURACY = 0.000001;

    @Test
    public void testNullReferenceEnvelope() {
        ReferencedEnvelope envelope = ViewportModel.getNullReferenceEnvelope();

        assertEquals(0, envelope.getMinX(), 0);
        assertEquals(0, envelope.getMinY(), 0);
        assertEquals(0, envelope.getWidth(), 0);
        assertEquals(0, envelope.getHeight(), 0);
        assertSame(ViewportModel.BAD_DEFAULT, envelope.getCoordinateReferenceSystem());
        // a 0x0 envelope is not a "null" envelope in the sense of Envelope#isNull()
        assertFalse(envelope.isNull());
        assertEquals(envelope, ViewportModel.getNullReferenceEnvelope());
    }

    /**
     * Without explicitly set bounds the viewport model computes the extent of its layers.
     */
    @Test
    public void testGetBoundsWithoutBoundsCoversLayers() throws Exception {
        Map map = MapTests.createDefaultMap("boundsLayers", 4, true, new Dimension(500, 500)); //$NON-NLS-1$
        ViewportModel viewportModel = map.getViewportModelInternal();
        clearBounds(viewportModel);

        ReferencedEnvelope bounds = viewportModel.getBounds();

        assertNotNull(bounds);
        assertNotEquals(ViewportModel.getNullReferenceEnvelope(), bounds);
        assertTrue(CRS.equalsIgnoreMetadata(viewportModel.getCRS(),
                bounds.getCoordinateReferenceSystem()));
        assertContainsLayerBounds(viewportModel, bounds);
        // the computed bounds are kept
        assertSame(bounds, viewportModel.getBounds());
    }

    /**
     * The bounds returned must be in the CRS of the viewport model, even if the map has no layers
     * to compute the extent from.
     */
    @Test
    public void testGetBoundsWithoutLayersIsInViewportCRS() throws Exception {
        Map map = ProjectFactory.eINSTANCE.createMap(
                ProjectPlugin.getPlugin().getProjectRegistry().getDefaultProject(),
                "boundsNoLayers", Collections.emptyList()); //$NON-NLS-1$
        ViewportModel viewportModel = map.getViewportModelInternal();
        viewportModel.setCRS(DefaultEngineeringCRS.GENERIC_2D);
        clearBounds(viewportModel);

        ReferencedEnvelope bounds = viewportModel.getBounds();

        assertNotNull(bounds);
        assertTrue("bounds are in " + bounds.getCoordinateReferenceSystem() //$NON-NLS-1$
                + " but the viewport CRS is " + viewportModel.getCRS(), //$NON-NLS-1$
                CRS.equalsIgnoreMetadata(viewportModel.getCRS(),
                        bounds.getCoordinateReferenceSystem()));
    }

    @Test
    public void testZoomToExtentCoversLayers() throws Exception {
        Map map = MapTests.createDefaultMap("zoomExtent", 4, true, new Dimension(500, 500)); //$NON-NLS-1$
        ViewportModel viewportModel = map.getViewportModelInternal();
        viewportModel.setBounds(1000, 1100, 1000, 1100);

        viewportModel.zoomToExtent();

        assertContainsLayerBounds(viewportModel, viewportModel.getBounds());
    }

    /**
     * Unsetting the bounds (EMF) must make the viewport model compute the extent again.
     */
    @Test
    public void testUnsetBoundsComputesExtent() throws Exception {
        Map map = MapTests.createDefaultMap("unsetBounds", 4, true, new Dimension(500, 500)); //$NON-NLS-1$
        ViewportModel viewportModel = map.getViewportModelInternal();
        viewportModel.setBounds(1000, 1100, 1000, 1100);

        viewportModel.eUnset(RenderPackage.Literals.VIEWPORT_MODEL__BOUNDS);

        assertFalse(viewportModel.eIsSet(RenderPackage.Literals.VIEWPORT_MODEL__BOUNDS));
        assertContainsLayerBounds(viewportModel, viewportModel.getBounds());
    }

    /**
     * When the display gets smaller the bounds shrink by the same factor, keeping the upper left
     * corner.
     */
    @Test
    public void testSizeChangedSmallerShrinksBounds() throws Exception {
        Map map = MapTests.createDefaultMap("sizeSmaller", 4, true, new Dimension(500, 500)); //$NON-NLS-1$
        ViewportModel viewportModel = map.getViewportModelInternal();
        ReferencedEnvelope before = new ReferencedEnvelope(viewportModel.getBounds());

        sizeChanged(map, new Dimension(500, 500), new Dimension(250, 250));

        ReferencedEnvelope after = viewportModel.getBounds();
        assertEquals(before.getWidth() / 2, after.getWidth(), ACCURACY);
        assertEquals(before.getHeight() / 2, after.getHeight(), ACCURACY);
        assertEquals(before.getMinX(), after.getMinX(), ACCURACY);
        assertEquals(before.getMaxY(), after.getMaxY(), ACCURACY);
    }

    /**
     * When the display gets larger the bounds grow and the listeners get the old and the new
     * bounds.
     */
    @Test
    public void testSizeChangedLargerNotifiesNewBounds() throws Exception {
        Map map = MapTests.createDefaultMap("sizeLarger", 4, true, new Dimension(500, 500)); //$NON-NLS-1$
        ViewportModel viewportModel = map.getViewportModelInternal();
        ReferencedEnvelope before = new ReferencedEnvelope(viewportModel.getBounds());

        // notifications are only sent if someone listens on the EMF object
        viewportModel.eAdapters().add(new AdapterImpl());
        List<ViewportModelEvent> events = Collections.synchronizedList(new ArrayList<>());
        viewportModel.addViewportModelListener(events::add);

        sizeChanged(map, new Dimension(500, 500), new Dimension(1000, 1000));

        ReferencedEnvelope after = viewportModel.getBounds();
        assertEquals(before.getWidth() * 2, after.getWidth(), ACCURACY);
        assertEquals(before.getHeight() * 2, after.getHeight(), ACCURACY);

        ViewportModelEvent boundsEvent = null;
        for (ViewportModelEvent event : events) {
            if (event.getType() == EventType.BOUNDS) {
                boundsEvent = event;
            }
        }
        assertNotNull("no bounds event was sent", boundsEvent); //$NON-NLS-1$
        assertEquals(after, boundsEvent.getNewValue());
        assertTrue(before.equals((Envelope) boundsEvent.getOldValue()));
    }

    /**
     * Calls sizeChanged outside of the UI thread so the viewport model handles it synchronously.
     */
    private static void sizeChanged(Map map, Dimension oldSize, Dimension newSize)
            throws InterruptedException {
        ViewportModel viewportModel = map.getViewportModelInternal();
        MapDisplayEvent event = new MapDisplayEvent(
                map.getRenderManagerInternal().getMapDisplay(), oldSize, newSize);
        Thread thread = new Thread(() -> viewportModel.sizeChanged(event));
        thread.start();
        thread.join();
    }

    private static void assertContainsLayerBounds(ViewportModel viewportModel,
            ReferencedEnvelope bounds) {
        for (ILayer layer : viewportModel.getMap().getMapLayers()) {
            ReferencedEnvelope layerBounds = layer.getBounds(new NullProgressMonitor(),
                    viewportModel.getCRS());
            assertTrue(bounds + " does not contain the layer bounds " + layerBounds, //$NON-NLS-1$
                    bounds.contains((Envelope) layerBounds));
        }
    }

    /**
     * Brings the viewport model back to the state before any bounds were set.
     */
    private static void clearBounds(ViewportModel viewportModel) throws Exception {
        Field bounds = ViewportModelImpl.class.getDeclaredField("bounds"); //$NON-NLS-1$
        bounds.setAccessible(true);
        bounds.set(viewportModel, null);
    }
}
