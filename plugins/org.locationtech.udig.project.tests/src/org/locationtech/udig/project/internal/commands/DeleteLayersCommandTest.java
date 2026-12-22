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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;

import java.awt.Dimension;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.junit.Before;
import org.junit.Test;
import org.locationtech.udig.catalog.tests.CatalogTests;
import org.locationtech.udig.project.ILayer;
import org.locationtech.udig.project.internal.Layer;
import org.locationtech.udig.project.internal.Map;
import org.locationtech.udig.project.tests.support.AbstractProjectTestCase;
import org.locationtech.udig.project.tests.support.MapTests;

public class DeleteLayersCommandTest extends AbstractProjectTestCase {

    private Map map;

    private List<Layer> before;

    @Before
    public void setUp() throws Exception {
        map = MapTests.createDefaultMap("deleteLayers0", 2, true, new Dimension(10, 10)); //$NON-NLS-1$
        for (int i = 1; i < 5; i++) {
            map.getLayersInternal().add(map.getLayerFactory()
                    .createLayer(CatalogTests.createGeoResource("deleteLayers" + i, 2, true))); //$NON-NLS-1$
        }
        before = new ArrayList<>(map.getLayersInternal());
    }

    @Test
    public void undoRestoresLayerAtItsPosition() throws Exception {
        DeleteLayersCommand command = delete(2);

        assertEquals(Arrays.asList(before.get(0), before.get(1), before.get(3), before.get(4)),
                map.getLayersInternal());

        command.rollback(new NullProgressMonitor());

        assertEquals(before, map.getLayersInternal());
    }

    @Test
    public void undoRestoresSeveralLayersAtTheirPositions() throws Exception {
        DeleteLayersCommand command = delete(4, 0, 2);

        assertEquals(Arrays.asList(before.get(1), before.get(3)), map.getLayersInternal());

        command.rollback(new NullProgressMonitor());

        assertEquals(before, map.getLayersInternal());
    }

    @Test
    public void redoAfterUndoDeletesAgain() throws Exception {
        DeleteLayersCommand command = delete(1, 2);
        command.rollback(new NullProgressMonitor());
        command.run(new NullProgressMonitor());

        assertEquals(Arrays.asList(before.get(0), before.get(3), before.get(4)),
                map.getLayersInternal());

        command.rollback(new NullProgressMonitor());

        assertEquals(before, map.getLayersInternal());
    }

    @Test
    public void undoRestoresSelectedLayer() throws Exception {
        map.getEditManagerInternal().setSelectedLayer(before.get(2));

        DeleteLayersCommand command = delete(2);
        assertSame(before.get(3), map.getEditManager().getSelectedLayer());

        command.rollback(new NullProgressMonitor());

        assertSame(before.get(2), map.getEditManager().getSelectedLayer());
    }

    @Test
    public void undoRestoresColourScheme() throws Exception {
        String id = before.get(2).getID().toString();
        int colour = map.getColourScheme().indexOf(id);

        DeleteLayersCommand command = delete(2);
        assertFalse(map.getColourScheme().getIdMap().containsKey(id));

        command.rollback(new NullProgressMonitor());

        assertEquals(colour, map.getColourScheme().indexOf(id));
    }

    private DeleteLayersCommand delete(int... positions) throws Exception {
        ILayer[] layers = Arrays.stream(positions).mapToObj(before::get).toArray(ILayer[]::new);
        DeleteLayersCommand command = new DeleteLayersCommand(layers);
        command.setMap(map);
        command.run(new NullProgressMonitor());
        return command;
    }
}
