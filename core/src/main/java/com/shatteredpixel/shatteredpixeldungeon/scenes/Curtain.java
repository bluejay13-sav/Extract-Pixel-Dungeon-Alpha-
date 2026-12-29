/*
 * Extract Pixel Dungeon, a fork of Shattered Pixel Dungeon
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;

public class Curtain extends ColorBlock {

	private static final float TIME = 0.3f;

	private final Runnable then;
	private float time = 0;

	private Curtain( Runnable then ){
		super( PixelScene.uiCamera.width, PixelScene.uiCamera.height, 0xFF000000 );
		camera = PixelScene.uiCamera;
		alpha( 0 );
		this.then = then;
	}

	public static void fall( Runnable then ){
		Game.runOnRenderThread( () -> {
			if (Game.scene() instanceof GameScene) ((GameScene) Game.scene()).addToFront( new Curtain( then ) );
			else then.run();
		} );
	}

	@Override
	public void update() {
		super.update();
		if (time >= TIME) return;
		time += Game.elapsed;
		alpha( Math.min( 1, time / TIME ) );
		if (time >= TIME) then.run();
	}
}
