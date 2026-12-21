/* uDig - User Friendly Desktop Internet GIS client
 * https://locationtech.org/projects/technology.udig
 * (C) 2026, Eclipse Foundation
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Refractions BSD
 * License v1.0 (http://udig.refractions.net/files/bsd3-v10.html).
 */
package org.locationtech.udig.catalog.wmsc.server;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import org.junit.Before;
import org.junit.Test;
import org.locationtech.jts.geom.Envelope;

/**
 * Reproduces the broken equals/hashCode contract of {@link WMSTile}: {@code equals} is based on
 * {@link WMSTile#getId()}, but {@code hashCode} is inherited from {@link Object}.
 * <p>
 * The hash set tests mimic the usage of {@code importantTiles} in
 * {@code TiledRenderManagerDynamic}, which is a synchronized {@code HashSet<Tile>} where tiles are
 * added and removed depending on their state.
 * </p>
 */
public class WMSTileEqualsHashCodeTest {

    private static final double SCALE = 5000.0;

    private WMSTile tile;

    private WMSTile sameTileOtherInstance;

    @Before
    public void setUp() {
        tile = new WMSTile(null, null, new Envelope(0, 10, 0, 10), SCALE);
        sameTileOtherInstance = new WMSTile(null, null, new Envelope(0, 10, 0, 10), SCALE);

        // preconditions: two different instances which are equal by id
        assertNotSame(tile, sameTileOtherInstance);
        assertEquals(tile.getId(), sameTileOtherInstance.getId());
        assertEquals(tile, sameTileOtherInstance);
    }

    @Test
    public void equalTilesHaveEqualHashCodes() {
        assertEquals("equal tiles must have equal hash codes", tile.hashCode(), //$NON-NLS-1$
                sameTileOtherInstance.hashCode());
    }

    @Test
    public void removeFromHashSetWithEqualInstance() {
        Set<Tile> importantTiles = Collections.synchronizedSet(new HashSet<>());
        importantTiles.add(tile);

        importantTiles.remove(sameTileOtherInstance);

        assertTrue("tile should have been removed by an equal instance", //$NON-NLS-1$
                importantTiles.isEmpty());
    }

    @Test
    public void addEqualInstanceToHashSetDoesNotDuplicate() {
        Set<Tile> importantTiles = Collections.synchronizedSet(new HashSet<>());
        importantTiles.add(tile);

        importantTiles.add(sameTileOtherInstance);

        assertEquals("equal tiles must be stored only once", 1, importantTiles.size()); //$NON-NLS-1$
    }

    @Test
    public void hashSetContainsEqualInstance() {
        Set<Tile> importantTiles = Collections.synchronizedSet(new HashSet<>());
        importantTiles.add(tile);

        assertTrue("set should contain an equal tile instance", //$NON-NLS-1$
                importantTiles.contains(sameTileOtherInstance));
    }
}
