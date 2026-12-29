/*
 * Extract Pixel Dungeon, a fork of Shattered Pixel Dungeon
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.levels.AlleyLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.BacklaneLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.BayLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.HideoutLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.PortLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrintlaneLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;

public class LoadingPicture extends Image {

	private static final int WIDTH = 320, HEIGHT = 180;
	private static final float STEP = 0.35f;

	public final String name; //of the place, or null
	private final int frames;
	private int shown = 0;
	private float time = 0;

	public LoadingPicture( int depth, int branch ){
		super();
		String file = "night", place = null;
		if (branch == 2){
			switch (depth){
				case HideoutLevel.DEPTH:
					file = "hideout";
					place = Messages.get( HideoutLevel.class, "home" );
					break;
				case BayLevel.DEPTH:
					file = "bay";
					place = Messages.get( HideoutLevel.class, "bay_name" );
					break;
				case PortLevel.DEPTH:
					file = "port";
					place = Messages.get( HideoutLevel.class, "port_name" );
					break;
				case AlleyLevel.DEPTH: case BacklaneLevel.DEPTH: case PrintlaneLevel.DEPTH:
					file = "alley";
					break;
				//the lobby and the street, still whole
				case 1: case 2:
					break;
				default:
					file = "after";
			}
		}
		name = place;
		texture( "splashes/load_" + file + ".png" );
		frames = texture.height / HEIGHT;
		frame( 0, 0, WIDTH, HEIGHT );
	}

	//over all of the screen, each of its points a whole number of the screen's
	public void cover( float width, float height, float zoom ){
		int n = (int) Math.ceil( Math.max( width * zoom / WIDTH, height * zoom / HEIGHT ) - 0.01f );
		scale.set( n / zoom );
		x = Math.round( (width - width()) / 2 * zoom ) / zoom;
		y = Math.round( (height - height()) / 2 * zoom ) / zoom;
	}

	@Override
	public void update() {
		super.update();
		if (frames == 1) return;
		time += Game.elapsed;
		//there and back again
		int k = (int) (time / STEP) % (2 * frames - 2);
		if (k >= frames) k = 2 * frames - 2 - k;
		if (k != shown){
			shown = k;
			frame( 0, k * HEIGHT, WIDTH, HEIGHT );
		}
	}
}
