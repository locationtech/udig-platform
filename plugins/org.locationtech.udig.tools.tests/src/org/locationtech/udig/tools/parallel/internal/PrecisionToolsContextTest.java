/* uDig - User Friendly Desktop Internet GIS client
 * http://udig.refractions.net
 * (C) 2026, Open Source Geospatial Foundation (OSGeo)
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Refractions BSD
 * License v1.0 (http://udig.refractions.net/files/bsd3-v10.html).
 */
package org.locationtech.udig.tools.parallel.internal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.locationtech.jts.geom.Coordinate;

public class PrecisionToolsContextTest {

    private PrecisionToolsContext context;

    private List<PropertyChangeEvent> events;

    private PropertyChangeListener listener;

    @Before
    public void setUp() {
        context = new PrecisionToolsContext() {
            @Override
            public void initContext() {
                // nothing to initialize
            }
        };
        events = new ArrayList<>();
        listener = events::add;
    }

    @Test
    public void updateInformsListener() {
        context.addPropertyChangeListener(listener);

        context.update(PrecisionToolsContext.UPDATE_VIEW);

        assertEquals(1, events.size());
        PropertyChangeEvent event = events.get(0);
        assertSame(context, event.getSource());
        assertEquals(PrecisionToolsContext.UPDATE_PROPERTY, event.getPropertyName());
        assertEquals(PrecisionToolsContext.UPDATE_VIEW, event.getNewValue());
    }

    @Test
    public void sameUpdateTwiceInformsListenerTwice() {
        context.addPropertyChangeListener(listener);

        context.update(PrecisionToolsContext.UPDATE_LAYER);
        context.update(PrecisionToolsContext.UPDATE_LAYER);

        assertEquals(2, events.size());
    }

    @Test
    public void setInitialCoordinateSendsUpdateLayer() {
        context.addPropertyChangeListener(listener);

        context.setInitialCoordinate(new Coordinate(1, 2));

        assertEquals(1, events.size());
        assertEquals(PrecisionToolsContext.UPDATE_LAYER, events.get(0).getNewValue());
    }

    @Test
    public void listenerAddedTwiceIsInformedOnce() {
        context.addPropertyChangeListener(listener);
        context.addPropertyChangeListener(listener);

        context.update(PrecisionToolsContext.UPDATE_ERROR);

        assertEquals(1, events.size());
    }

    @Test
    public void removedListenerIsNotInformed() {
        context.addPropertyChangeListener(listener);
        context.removePropertyChangeListener(listener);

        context.update(PrecisionToolsContext.UPDATE_LAYER);

        assertTrue(events.isEmpty());
    }

    @Test
    public void removeAllListeners() {
        List<PropertyChangeEvent> otherEvents = new ArrayList<>();
        context.addPropertyChangeListener(listener);
        context.addPropertyChangeListener(otherEvents::add);

        context.removeAllPropertyChangeListeners();
        context.update(PrecisionToolsContext.UPDATE_LAYER);

        assertTrue(events.isEmpty());
        assertTrue(otherEvents.isEmpty());
    }
}
