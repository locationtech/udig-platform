/*
 *    uDig - User Friendly Desktop Internet GIS client
 *    http://udig.refractions.net
 *    (C) 2012, Refractions Research Inc.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Refractions BSD
 * License v1.0 (http://udig.refractions.net/files/bsd3-v10.html).
 */
package org.locationtech.udig.project.internal.commands;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map.Entry;
import java.util.TreeMap;

import org.locationtech.udig.project.ILayer;
import org.locationtech.udig.project.command.AbstractCommand;
import org.locationtech.udig.project.command.UndoableMapCommand;
import org.locationtech.udig.project.internal.Layer;
import org.locationtech.udig.project.internal.Map;
import org.locationtech.udig.project.internal.Messages;

import org.eclipse.core.runtime.IProgressMonitor;

/**
 * Deletes specified layers from the map.
 * <p>
 *
 * @author Vitalus
 * @since UDIG 1.1.0
 */
public class DeleteLayersCommand extends AbstractCommand implements UndoableMapCommand {

    private List<ILayer> removedLayers = null;

    /** removed layers by their position in the map, lowest position first */
    private final TreeMap<Integer, Layer> positions = new TreeMap<>();

    /** colour index in the colour scheme of the map by layer id */
    private final java.util.Map<String, Integer> colours = new HashMap<>();

    private Map map = null;

    private ILayer selectedLayer;

    /**
     * @param layers
     */
    public DeleteLayersCommand(ILayer[] layers) {

        removedLayers = new ArrayList<ILayer>();
        for (int i = 0; i < layers.length; i++) {
            removedLayers.add(layers[i]);
            if (map == null)
                map = ((Layer) layers[i]).getMapInternal();
        }
    }

    /**
     * @see org.locationtech.udig.project.command.UndoableCommand#rollback()
     */
    public void rollback(IProgressMonitor monitor) throws Exception {
        List<Layer> layers = map.getLayersInternal();
        for (Entry<Integer, Layer> entry : positions.entrySet()) {
            Layer layer = entry.getValue();
            if (!layers.contains(layer)) {
                layers.add(Math.min(entry.getKey(), layers.size()), layer);
            }
        }
        map.getColourScheme().getIdMap().putAll(colours);
        if (selectedLayer != null)
            map.getEditManagerInternal().setSelectedLayer((Layer) selectedLayer);
    }

    /**
     * @see org.locationtech.udig.project.command.MapCommand#run()
     */
    public void run(IProgressMonitor monitor) throws Exception {

        selectedLayer = map.getEditManager().getSelectedLayer();
        if (!DeleteLayerCommand.selectNewLayer(map, removedLayers))
            selectedLayer = null;

        List<Layer> layers = map.getLayersInternal();
        positions.clear();
        colours.clear();
        for (ILayer layer : removedLayers) {
            int position = layers.indexOf(layer);
            if (position >= 0) {
                positions.put(position, (Layer) layer);
            }
        }
        layers.removeAll(removedLayers);
        for (Layer layer : positions.values()) {
            String id = layer.getID().toString();
            int colour = map.getColourScheme().indexOf(id);
            // remove from scheme
            if (map.getColourScheme().removeItem(id, layer.getDefaultColor())) {
                colours.put(id, colour);
            }
        }

    }

    /**
     * @see org.locationtech.udig.project.command.MapCommand#getName()
     */
    public String getName() {
        // TODO Internationalization
        return Messages.DeleteLayersCommand_name;
    }
}
