/* uDig - User Friendly Desktop Internet GIS client
 * https://locationtech.org/projects/technology.udig
 * (C) 2026, Eclipse Foundation
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Refractions BSD
 * License v1.0 (http://udig.refractions.net/files/bsd3-v10.html).
 */
package org.locationtech.udig.tests.catalog.wmt;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import org.junit.Before;
import org.junit.Test;
import org.locationtech.udig.catalog.internal.wmt.tile.OSMTile;
import org.locationtech.udig.catalog.internal.wmt.tile.OSMTile.OSMTileName;
import org.locationtech.udig.catalog.internal.wmt.tile.OSMTile.OSMTileName.OSMZoomLevel;
import org.locationtech.udig.catalog.internal.wmt.tile.WMTTile;
import org.locationtech.udig.catalog.internal.wmt.wmtsource.OSMMapnikSource;
import org.locationtech.udig.catalog.internal.wmt.wmtsource.OSMSource;
import org.locationtech.udig.catalog.internal.wmt.wmtsource.WMTSource;
import org.locationtech.udig.catalog.internal.wmt.wmtsource.WMTSourceFactory;
import org.locationtech.udig.catalog.wmsc.server.Tile;

/**
 * Reproduces the broken equals/hashCode contract of {@link WMTTile} and its helper classes
 * ({@link OSMTileName}, {@link OSMZoomLevel}): {@code equals} is overridden, {@code hashCode} is
 * inherited from {@link Object}.
 * <p>
 * The hash set tests mimic the usage of {@code importantTiles} in
 * {@code TiledRenderManagerDynamic}, which is a synchronized {@code HashSet<Tile>} where tiles are
 * added and removed depending on their state.
 * </p>
 */
public class WMTTileEqualsHashCodeTest {

    private static final int X = 33;

    private static final int Y = 21;

    private static final int ZOOM = 6;

    private OSMSource osmSource;

    private OSMTile tile;

    private OSMTile sameTileOtherInstance;

    @Before
    public void setUp() {
        osmSource = (OSMMapnikSource) WMTSourceFactory.createSource(null,
                WMTSource.getRelatedServiceUrl(OSMMapnikSource.class), null, true);

        tile = new OSMTile(X, Y, new OSMZoomLevel(ZOOM), osmSource);
        sameTileOtherInstance = new OSMTile(X, Y, new OSMZoomLevel(ZOOM), osmSource);

        // preconditions: two different instances which are equal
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
    public void equalTileNamesHaveEqualHashCodes() {
        OSMTileName name = new OSMTileName(X, Y, new OSMZoomLevel(ZOOM), osmSource);
        OSMTileName sameName = new OSMTileName(X, Y, new OSMZoomLevel(ZOOM), osmSource);
        assertEquals(name, sameName);

        assertEquals("equal tile names must have equal hash codes", name.hashCode(), //$NON-NLS-1$
                sameName.hashCode());
    }

    @Test
    public void equalZoomLevelsHaveEqualHashCodes() {
        OSMZoomLevel zoomLevel = new OSMZoomLevel(ZOOM);
        OSMZoomLevel sameZoomLevel = new OSMZoomLevel(ZOOM);
        assertEquals(zoomLevel, sameZoomLevel);

        assertEquals("equal zoom levels must have equal hash codes", zoomLevel.hashCode(), //$NON-NLS-1$
                sameZoomLevel.hashCode());
    }

    /**
     * {@link OSMTile#equals(Object)} only accepts other {@link OSMTile} instances, whereas
     * {@link WMTTile#equals(Object)} accepts every {@link Tile} with the same id. Comparing an
     * OSMTile with another WMTTile with the same id gives different results depending on which side
     * equals is called on.
     */
    @Test
    public void equalsIsSymmetricBetweenOSMTileAndOtherWMTTile() {
        OSMTileName tileName = new OSMTileName(X, Y, new OSMZoomLevel(ZOOM), osmSource);
        WMTTile otherWmtTile = new WMTTile(OSMTile.getExtentFromTileName(tileName), tileName) {
            @Override
            public WMTTile getRightNeighbour() {
                return null;
            }

            @Override
            public WMTTile getLowerNeighbour() {
                return null;
            }
        };
        assertEquals(tile.getId(), otherWmtTile.getId());

        assertEquals("equals must be symmetric", otherWmtTile.equals(tile), //$NON-NLS-1$
                tile.equals(otherWmtTile));
    }
}
