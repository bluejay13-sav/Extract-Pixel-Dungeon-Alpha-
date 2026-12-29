/*
 * Extract Pixel Dungeon, a fork of Shattered Pixel Dungeon
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.utils.PointF;

public class StairWalk extends Gizmo {

	private static final float OFF = 0.3f, ON = 0.32f;
	private static final float RUN = 25, RISE = 0.56f, FLAT = 5, IN = 11, STRAIGHT = 11, DARK = 0.85f;

	//one end of them: where their foot is, which way they lie from it, and is it the lower one
	public static class End {
		final int foot, sx, sy;
		final boolean lower;

		public End( int foot, int step, int width, boolean lower ){
			this.foot = foot;
			this.sx = Integer.signum( step % width - foot % width );
			this.sy = Integer.signum( step / width - foot / width );
			this.lower = lower;
		}
	}

	private final HeroSprite who;
	private final End off, on;
	private final int from, to;
	private final Runnable there, done;
	private final ColorBlock dark;
	private float time = 0;
	private boolean arrived = false;

	//there: he is to be put on the other floor (cell to); done: he stands there
	public StairWalk( HeroSprite who, int from, End off, int to, End on, Runnable there, Runnable done ){
		this.who = who;
		this.from = from;
		this.off = off;
		this.to = to;
		this.on = on;
		this.there = there;
		this.done = done;
		dark = new ColorBlock( PixelScene.uiCamera.width, PixelScene.uiCamera.height, 0xFF000000 );
		dark.camera = PixelScene.uiCamera;
		dark.alpha( 0 );
		GameScene.effectOverFog( dark );
		who.play( who.running() );
		show( off, from, 0 );
	}

	//k: 0 where he stands on that floor, 1 out of sight
	private void show( End e, int cell, float k ){
		PointF stood = who.worldToCamera( cell ), foot = who.worldToCamera( e.foot );
		float dx, dy, alpha;
		if (e.sx == 0){
			dx = 0;
			dy = e.sy * STRAIGHT * k;
			alpha = (1 - k) / 0.4f;
		} else if (e.lower){
			dx = e.sx * RUN * k;
			dy = -Math.max( 0, RUN * k - FLAT ) * RISE;
			alpha = (1 - k) / 0.3f;
		} else {
			dx = e.sx * IN * k;
			dy = 0;
			alpha = (1 - k) / 0.6f;
		}
		//from where he stands to their foot, if that is another cell
		float off = Math.max( 0, 1 - k * 2.5f );
		who.x = foot.x + (stood.x - foot.x) * off + dx;
		who.y = foot.y + (stood.y - foot.y) * off + dy;
		who.alpha( Math.max( 0, Math.min( 1, alpha ) ) );
	}

	@Override
	public void update() {
		//(a long picture, as the other floor comes into sight, must not swallow the way)
		time += Math.min( 0.05f, Game.elapsed );
		if (!arrived){
			if (off.sx != 0) who.flipHorizontal = off.sx < 0;
			show( off, from, Math.min( 1, time / OFF ) );
			dark.alpha( DARK * Math.max( 0, Math.min( 1, (time - OFF + 0.1f) / 0.1f ) ) );
			if (time < OFF) return;
			arrived = true;
			time = 0;
			there.run();
			who.play( who.running() );
			show( on, to, 1 );
			return;
		}
		if (on.sx != 0) who.flipHorizontal = on.sx > 0;
		show( on, to, 1 - Math.min( 1, time / ON ) );
		dark.alpha( DARK * Math.max( 0, 1 - time / 0.12f ) );
		if (time < ON) return;
		dark.killAndErase();
		who.alpha( 1 );
		who.point( who.worldToCamera( to ) );
		who.idle();
		killAndErase();
		done.run();
	}
}
