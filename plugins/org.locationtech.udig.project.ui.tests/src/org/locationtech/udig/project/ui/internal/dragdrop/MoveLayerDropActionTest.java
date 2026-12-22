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
package org.locationtech.udig.project.ui.internal.dragdrop;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.junit.Before;
import org.junit.Test;
import org.locationtech.udig.AbstractProjectUITestCase;
import org.locationtech.udig.catalog.tests.CatalogTests;
import org.locationtech.udig.project.command.AbstractCommand;
import org.locationtech.udig.project.command.PostDeterminedEffectCommand;
import org.locationtech.udig.project.command.UndoableMapCommand;
import org.locationtech.udig.project.internal.Layer;
import org.locationtech.udig.project.internal.Map;
import org.locationtech.udig.project.tests.support.MapTests;
import org.locationtech.udig.ui.IDropAction;
import org.locationtech.udig.ui.ViewerDropLocation;

public class MoveLayerDropActionTest extends AbstractProjectUITestCase {

    private Map source;

    private Map destination;

    private List<Layer> sourceLayers;

    private List<Layer> destinationLayers;

    @Before
    public void setUp() throws Exception {
        createMaps(0);
    }

    @Test
    public void layerIsNeverLost() throws Exception {
        for (int i = 1; i <= 10; i++) {
            createMaps(i);
            Layer layer = sourceLayers.get(1);

            drop(new MoveLayerDropAction(), destination, layer);

            assertEquals("source map, attempt " + i, //$NON-NLS-1$
                    Arrays.asList(sourceLayers.get(0), sourceLayers.get(2)),
                    source.getLayersInternal());
            assertEquals("destination map, attempt " + i, //$NON-NLS-1$
                    Arrays.asList(destinationLayers.get(0), destinationLayers.get(1),
                            destinationLayers.get(2), layer),
                    destination.getLayersInternal());
        }
    }

    @Test
    public void undoAndRedoOfMove() throws Exception {
        Layer layer = sourceLayers.get(1);
        drop(new MoveLayerDropAction(), destination, layer);
        List<Layer> moved = new ArrayList<>(destination.getLayersInternal());

        destination.undo();
        waitForCommands();

        assertEquals(sourceLayers, source.getLayersInternal());
        assertEquals(destinationLayers, destination.getLayersInternal());

        destination.redo();
        waitForCommands();

        assertEquals(Arrays.asList(sourceLayers.get(0), sourceLayers.get(2)),
                source.getLayersInternal());
        assertEquals(moved, destination.getLayersInternal());
    }

    @Test
    public void dropOnLayerMovesToItsPosition() throws Exception {
        Object[] layers = { sourceLayers.get(0), sourceLayers.get(2) };

        drop(new MoveLayerDropActionLayer(), destinationLayers.get(1), layers);

        assertEquals(Arrays.asList(sourceLayers.get(1)), source.getLayersInternal());
        assertEquals(
                Arrays.asList(destinationLayers.get(0), sourceLayers.get(0), sourceLayers.get(2),
                        destinationLayers.get(1), destinationLayers.get(2)),
                destination.getLayersInternal());
    }

    private void drop(IDropAction action, Object target, Object data) {
        action.init(null, null, ViewerDropLocation.ON, target, data);
        assertTrue(action.accept());
        action.perform(new NullProgressMonitor());
        waitForCommands();
    }

    /** The commands of a map are run in order, so all earlier ones are done after this. */
    private void waitForCommands() {
        source.sendCommandSync(new NoOperation());
        destination.sendCommandSync(new NoOperation());
    }

    private void createMaps(int number) throws Exception {
        source = createMap("moveSource" + number); //$NON-NLS-1$
        destination = createMap("moveDestination" + number); //$NON-NLS-1$
        sourceLayers = new ArrayList<>(source.getLayersInternal());
        destinationLayers = new ArrayList<>(destination.getLayersInternal());
    }

    private Map createMap(String name) throws Exception {
        Map map = MapTests.createDefaultMap(name, 2, true, null, false);
        for (int i = 1; i < 3; i++) {
            map.getLayersInternal().add(map.getLayerFactory()
                    .createLayer(CatalogTests.createGeoResource(name + i, 2, true)));
        }
        return map;
    }

    private static class NoOperation extends AbstractCommand
            implements UndoableMapCommand, PostDeterminedEffectCommand {

        @Override
        public String getName() {
            return "no operation"; //$NON-NLS-1$
        }

        /** @return false, so that the command is not added to the undo history */
        @Override
        public boolean execute(IProgressMonitor monitor) throws Exception {
            return false;
        }

        @Override
        public void run(IProgressMonitor monitor) throws Exception {
            // only used to wait
        }

        @Override
        public void rollback(IProgressMonitor monitor) throws Exception {
            // nothing to undo
        }
    }
}
