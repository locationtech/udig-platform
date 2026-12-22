/**
 * uDig - User Friendly Desktop Internet GIS client
 * http://udig.refractions.net
 * (C) 2026, Refractions Research Inc.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Refractions BSD
 * License v1.0 (http://udig.refractions.net/files/bsd3-v10.html).
 */
package org.locationtech.udig.project.internal.commands;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import java.awt.Dimension;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.junit.Before;
import org.junit.Test;
import org.locationtech.udig.catalog.IGeoResource;
import org.locationtech.udig.catalog.tests.CatalogTests;
import org.locationtech.udig.project.internal.Layer;
import org.locationtech.udig.project.internal.Map;
import org.locationtech.udig.project.tests.support.AbstractProjectTestCase;
import org.locationtech.udig.project.tests.support.MapTests;

public class AddLayersCommandTest extends AbstractProjectTestCase {

    private Map map;

    private Layer existing;

    private AddLayersCommand command;

    @Before
    public void setUp() throws Exception {
        map = MapTests.createDefaultMap("addLayers0", 2, true, new Dimension(10, 10)); //$NON-NLS-1$
        existing = map.getLayersInternal().get(0);
        List<IGeoResource> resources = Arrays.asList(
                CatalogTests.createGeoResource("addLayers1", 2, true), //$NON-NLS-1$
                CatalogTests.createGeoResource("addLayers2", 2, true)); //$NON-NLS-1$
        command = new AddLayersCommand(resources, 0);
        command.setMap(map);
        command.run(new NullProgressMonitor());
    }

    @Test
    public void undoRemovesAddedLayers() throws Exception {
        assertEquals(3, map.getLayersInternal().size());

        command.rollback(new NullProgressMonitor());

        assertEquals(Arrays.asList(existing), map.getLayersInternal());
        assertSame(existing, map.getEditManager().getSelectedLayer());
    }

    @Test
    public void redoAddsTheSameLayersAgain() throws Exception {
        List<Layer> added = new ArrayList<>(map.getLayersInternal());

        command.rollback(new NullProgressMonitor());
        command.run(new NullProgressMonitor());

        assertEquals(added, map.getLayersInternal());
        assertSame(added.get(0), map.getEditManager().getSelectedLayer());

        command.rollback(new NullProgressMonitor());

        assertEquals(Arrays.asList(existing), map.getLayersInternal());
    }
}
