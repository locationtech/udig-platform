/* uDig - User Friendly Desktop Internet GIS client
 * http://udig.refractions.net
 * (C) 2004, Refractions Research Inc.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Refractions BSD
 * License v1.0 (http://udig.refractions.net/files/bsd3-v10.html).
 */
package org.locationtech.udig.project.ui.internal.dragdrop;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;

import org.eclipse.core.runtime.IProgressMonitor;
import org.locationtech.udig.project.ILayer;
import org.locationtech.udig.project.IMap;
import org.locationtech.udig.project.command.UndoableComposite;
import org.locationtech.udig.project.internal.Layer;
import org.locationtech.udig.project.internal.commands.AddLayersCommand;
import org.locationtech.udig.project.internal.commands.DeleteLayersCommand;
import org.locationtech.udig.project.ui.ApplicationGIS;
import org.locationtech.udig.project.ui.internal.LayersView;
import org.locationtech.udig.project.ui.internal.LegendView;
import org.locationtech.udig.project.ui.internal.MapEditorPart;
import org.locationtech.udig.project.ui.internal.Messages;
import org.locationtech.udig.ui.IDropAction;

/**
 * Moves layers from one map to another when destination is a map or LayersView or MapEditor.
 *
 * @author Jesse
 * @since 1.1.0
 */
public class MoveLayerDropAction extends IDropAction {

    @Override
    public boolean accept() {
        Layer layer = toLayer(this);
        if (layer == null)
            return false;
        return layer.getMap() != getDestinationMap();
    }

    private IMap getDestinationMap() {
        Object destination = getDestination();
        if (destination instanceof LayersView || destination instanceof LegendView
                || destination instanceof MapEditorPart) {
            return ApplicationGIS.getActiveMap();
        }
        return (IMap) destination;
    }

    static Layer toLayer(IDropAction action) {
        Layer layer;
        if (action.getData() instanceof Layer) {
            layer = (Layer) action.getData();
        } else {
            Object[] layers = (Object[]) action.getData();
            layer = (Layer) layers[0];
            // check that all layers are from same map
            for (Object layer2 : layers) {
                if (((ILayer) layer2).getMap() != layer.getMap())
                    return null;
            }
        }
        return layer;
    }

    @Override
    public void perform(IProgressMonitor monitor) {
        moveLayers(toCollection(getData()), getDestinationMap(), -1);
    }

    /**
     * Moves the layers to another map with a single command of that map. The layers have to be
     * removed from their old map before they are added: a layer knows only one map, so two
     * independent commands could remove it from the new map again.
     *
     * @param layers layers to move, all of the same map
     * @param destination map to move the layers to
     * @param index position in the destination map, or -1 to add the layers on top
     */
    static void moveLayers(Collection<Layer> layers, IMap destination, int index) {
        UndoableComposite command = new UndoableComposite();
        command.addCommand(new DeleteLayersCommand(layers.toArray(new Layer[0])));
        command.addCommand(new AddLayersCommand(layers, index));
        command.setName(Messages.MoveLayerDropAction_name);
        destination.sendCommandASync(command);
    }

    @SuppressWarnings("unchecked")
    public static Collection<Layer> toCollection(Object data2) {
        Collection<Layer> layers;
        if (data2 instanceof Layer) {
            layers = Collections.singleton((Layer) data2);
        } else {
            layers = new ArrayList<Layer>();
            Object[] array = (Object[]) data2;
            for (Object object : array) {
                if (object instanceof Layer) {
                    layers.add((Layer) object);
                }
            }
        }
        return layers;
    }

}
