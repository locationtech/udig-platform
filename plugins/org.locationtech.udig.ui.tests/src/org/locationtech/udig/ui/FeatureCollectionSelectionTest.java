/* uDig - User Friendly Desktop Internet GIS client
 * http://udig.refractions.net
 * (C) 2026, Open Source Geospatial Foundation (OSGeo)
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Refractions BSD
 * License v1.0 (http://udig.refractions.net/files/bsd3-v10.html).
 */
package org.locationtech.udig.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import org.geotools.data.DataUtilities;
import org.geotools.data.collection.ListFeatureCollection;
import org.geotools.feature.collection.DecoratingSimpleFeatureCollection;
import org.geotools.data.simple.SimpleFeatureIterator;
import org.geotools.feature.simple.SimpleFeatureBuilder;
import org.junit.Before;
import org.junit.Test;
import org.opengis.feature.simple.SimpleFeature;
import org.opengis.feature.simple.SimpleFeatureType;

public class FeatureCollectionSelectionTest {

    private static final long TIMEOUT_MILLIS = 20000;

    private SimpleFeatureType type;

    private List<SimpleFeature> features;

    private AtomicBoolean closed;

    @Before
    public void setUp() throws Exception {
        type = DataUtilities.createType("test", "name:String"); //$NON-NLS-1$ //$NON-NLS-2$
        features = new ArrayList<>();
        features.add(SimpleFeatureBuilder.build(type, new Object[] { "a" }, "f1")); //$NON-NLS-1$ //$NON-NLS-2$
        features.add(SimpleFeatureBuilder.build(type, new Object[] { "b" }, "f2")); //$NON-NLS-1$ //$NON-NLS-2$
        closed = new AtomicBoolean();
    }

    @Test
    public void iteratorReturnsAllFeaturesAndClosesAtEnd() {
        FeatureCollectionSelection selection = new FeatureCollectionSelection(
                new CloseTrackingCollection(type, features, closed));

        Iterator<?> iterator = selection.iterator();
        int count = 0;
        while (iterator.hasNext()) {
            iterator.next();
            count++;
        }

        assertEquals(2, count);
        assertTrue(closed.get());
    }

    @Test(timeout = 60000)
    public void openIteratorIsClosedWhenSelectionIsNoLongerUsed() throws Exception {
        WeakReference<FeatureCollectionSelection> selection = selectionWithOpenIterator();
        assertFalse(closed.get());

        collectGarbage(selection);

        long end = System.currentTimeMillis() + TIMEOUT_MILLIS;
        while (!closed.get() && System.currentTimeMillis() < end) {
            Thread.sleep(50);
        }
        assertTrue(closed.get());
    }

    /**
     * Creates a selection, reads the first feature with its iterator and keeps only a weak reference to the selection,
     * so that it can be garbage collected.
     */
    private WeakReference<FeatureCollectionSelection> selectionWithOpenIterator() {
        FeatureCollectionSelection selection = new FeatureCollectionSelection(
                new CloseTrackingCollection(type, features, closed));
        Iterator<?> iterator = selection.iterator();
        iterator.next();
        return new WeakReference<>(selection);
    }

    private static void collectGarbage(WeakReference<?> reference) throws InterruptedException {
        long end = System.currentTimeMillis() + TIMEOUT_MILLIS;
        while (reference.get() != null && System.currentTimeMillis() < end) {
            System.gc();
            Thread.sleep(50);
        }
        assertNull("still referenced", reference.get()); //$NON-NLS-1$
    }

    /**
     * Feature collection whose iterators record when they are closed. It decorates a {@link ListFeatureCollection},
     * because that one is also a {@link java.util.Collection} and the selection would iterate it without
     * {@link #features()}.
     */
    private static class CloseTrackingCollection extends DecoratingSimpleFeatureCollection {
        private final AtomicBoolean closed;

        CloseTrackingCollection(SimpleFeatureType type, List<SimpleFeature> list, AtomicBoolean closed) {
            super(new ListFeatureCollection(type, list));
            this.closed = closed;
        }

        @Override
        public SimpleFeatureIterator features() {
            SimpleFeatureIterator delegate = super.features();
            return new SimpleFeatureIterator() {
                @Override
                public boolean hasNext() {
                    return delegate.hasNext();
                }

                @Override
                public SimpleFeature next() {
                    return delegate.next();
                }

                @Override
                public void close() {
                    closed.set(true);
                    delegate.close();
                }
            };
        }
    }
}
