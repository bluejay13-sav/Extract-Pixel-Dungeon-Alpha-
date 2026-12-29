/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InputHold;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import com.watabou.utils.Callback;
import com.watabou.utils.DeviceCompat;

import java.util.HashSet;

public class WndGuide extends Window {

	private static final int FRAME_W = 352, FRAME_H = 208, COLUMNS = 5, GAP = 4, FPS = 8;
	private static final float SPEECH = 1.3f;

	private final Image film;
	private int frames, fps;
	private float time = 0;

	public WndGuide( String key, int frames ){
		super();
		this.frames = frames;
		//(those of the quests are a few pictures one after another, not a film)
		fps = FILMS.containsKey( key ) ? 1 : FPS;

		//whole dots on the screen, as large as there is room for
		float zoom = PixelScene.uiCamera.zoom;
		int dots = 1;
		while (FRAME_W * (dots + 1) / zoom <= Math.min( 200, PixelScene.uiCamera.width - 20 )
				&& FRAME_H * (dots + 1) / zoom <= PixelScene.uiCamera.height - 80) dots++;
		boolean thumb = com.shatteredpixel.shatteredpixeldungeon.ui.PhoneControls.on() && THUMB.containsKey( key );
		if (thumb){
			this.frames = THUMB.get( key );
			fps = 1;
		}
		film = new Image( "interfaces/guide_" + key + (thumb ? "_touch" : "") + ".png", 0, 0, FRAME_W, FRAME_H );
		film.scale.set( dots / zoom );
		if (com.shatteredpixel.shatteredpixeldungeon.ui.PhoneControls.on() && !com.shatteredpixel.shatteredpixeldungeon.ui.PhoneControls.up()){
			beside( key );
			return;
		}
		int width = Math.max( 130, Math.round( film.width() ) );

		RenderedTextBlock title = PixelScene.renderTextBlock( Messages.get( this, key + "_title" ), 9 );
		title.hardlight( TITLE_COLOR );
		title.setPos( 0, 0 );
		add( title );

		film.x = (width - film.width()) / 2f;
		film.y = title.bottom() + GAP;
		add( film );

		RenderedTextBlock text = PixelScene.renderTextBlock( Messages.get( this, key + (com.shatteredpixel.shatteredpixeldungeon.ui.PhoneControls.on() || !DeviceCompat.isDesktop() ? "_touch" : "_text") ), com.shatteredpixel.shatteredpixeldungeon.ui.PhoneControls.fit( 6, 7 ) );
		text.maxWidth( width );
		text.setPos( 0, film.y + film.height() + GAP );
		//(on a low screen wider, so that the button stays in sight)
		while (text.bottom() + GAP + 16 > PixelScene.uiCamera.height - 20 && width + 20 <= Math.min( 240, PixelScene.uiCamera.width - 20 )){
			width += 20;
			text.maxWidth( width );
			film.x = (width - film.width()) / 2f;
			text.setPos( 0, film.y + film.height() + GAP );
		}
		add( text );

		RedButton ok = new RedButton( Messages.get( this, "ok" ) ){
			@Override
			protected void onClick() {
				hide();
			}
		};
		ok.setRect( 0, text.bottom() + GAP, width, com.shatteredpixel.shatteredpixeldungeon.ui.PhoneControls.fit( 16, 24 ) );
		add( ok );
		resize( width, (int) ok.bottom() );
	}

	private void beside( String key ){
		float left = film.width() + 8;
		int words = (int) Math.min( 170, PixelScene.uiCamera.width - 16 - left );
		RenderedTextBlock title = PixelScene.renderTextBlock( Messages.get( this, key + "_title" ), 9 );
		title.maxWidth( words );
		title.hardlight( TITLE_COLOR );
		title.setPos( left, 0 );
		add( title );
		RenderedTextBlock text = PixelScene.renderTextBlock( Messages.get( this, key + "_touch" ), 7 );
		text.maxWidth( words );
		text.setPos( left, title.bottom() + 5 );
		add( text );
		float high = Math.max( film.height(), text.bottom() + 6 + 24 );
		film.x = 0;
		film.y = PixelScene.align( (high - film.height()) / 2f );
		add( film );
		RedButton ok = new RedButton( Messages.get( this, "ok" ) ){
			@Override
			protected void onClick() {
				hide();
			}
		};
		ok.setRect( left, high - 24, words, 24 );
		add( ok );
		resize( (int) left + words, (int) Math.ceil( high ) );
	}

	//(on a run) the ones read already: beaten and back in the park (StreetAfterLevel), he is not stopped by them again
	private static final HashSet<String> read = new HashSet<>();

	//has this one been shown on this run?
	public static boolean seen( String key ){
		return read.contains( Dungeon.seed + key );
	}

	//to be shown once more although it has been (BacklaneStory)
	public static void again( String key ){
		read.remove( Dungeon.seed + key );
	}

	//(pictures of each of those the quests show: art/tools/TeachArt.java, words art/quests/guides.mjs)
	private static final java.util.HashMap<String, Integer> FILMS = new java.util.HashMap<>();
	static {
		Object[] all = { "search", 3, "exit", 2, "listen", 1, "wound", 1, "cover", 2, "headset", 2, "shutter", 3, "night", 2, "plates", 1, "scope", 1, "window", 2, "key", 2, "hunger", 1,
				"walk", 3, "turn", 4, "load", 3, "recoil", 4, "guard", 4, "nade", 4, "weight", 3, "rounds", 1, "trade", 3, "facility", 1 };
		for (int i = 0; i < all.length; i += 2) FILMS.put( (String) all[i], (Integer) all[i + 1] );
	}
	private static final java.util.HashMap<String, Integer> THUMB = new java.util.HashMap<>();
	static {
		Object[] all = { "shoot", 5, "stone", 4, "search", 3, "plates", 3, "cover", 4,
				"walk", 3, "turn", 5, "load", 4, "recoil", 4, "guard", 4, "nade", 4, "weight", 3, "trade", 3 };
		for (int i = 0; i < all.length; i += 2) THUMB.put( (String) all[i], (Integer) all[i + 1] );
	}
	public static void shown( String key ){ if (FILMS.containsKey( key )) after( key, FILMS.get( key ) ); }


	private static final HashSet<String> told = new HashSet<>(), waits = new HashSet<>();
	private static boolean asked = false;

	private static boolean told( String key ){
		if (!asked){
			asked = true;
			for (String k : com.shatteredpixel.shatteredpixeldungeon.SPDSettings.guidesTold().split( " " )) told.add( k );
		}
		return told.contains( key );
	}

	private static void tell( String key ){
		if (told( key )) return;
		told.add( key );
		com.shatteredpixel.shatteredpixeldungeon.SPDSettings.guidesTold( String.join( " ", told ).trim() );
	}

	//as soon as nobody is in sight and no window is open
	public static void once( String key ){
		if (told( key ) || !waits.add( key )) return;
		after( key, true, () -> {
			tell( key );
			GameScene.show( new WndGuide( key, FILMS.get( key ) ) );
		} );
	}

	//before something is opened for the first time
	public static void before( String key, Runnable then ){
		if (told( key )){
			then.run();
			return;
		}
		tell( key );
		GameScene.show( new WndGuide( key, FILMS.get( key ) ){
			private boolean gone = false;
			@Override
			public void hide() {
				super.hide();
				if (gone) return;
				gone = true;
				Game.runOnRenderThread( () -> { if (Game.scene() instanceof GameScene) then.run(); } );
			}
		} );
	}

	//on a raid, before each of his turns: what he has got since the last one. One at a time
	private static final float REST = 40;
	private static float next = 0;

	public static void look( Hero hero ){
		if (!com.shatteredpixel.shatteredpixeldungeon.actors.hero.Load.on()) return;
		float now = com.shatteredpixel.shatteredpixeldungeon.actors.Actor.now();
		if (next > now + REST) next = 0;
		if (now < next || !waits.isEmpty()) return;
		String key = null;
		if (!told( "weight" ) && com.shatteredpixel.shatteredpixeldungeon.actors.hero.Load.step( hero ) != com.shatteredpixel.shatteredpixeldungeon.actors.hero.Load.Step.LIGHT) key = "weight";
		else if (!told( "nade" ) && hero.belongings.getItem( com.shatteredpixel.shatteredpixeldungeon.items.guns.TestGrenade.class ) != null) key = "nade";
		else if (!told( "rounds" )) for (com.shatteredpixel.shatteredpixeldungeon.items.guns.Ammo a : hero.belongings.getAllItems( com.shatteredpixel.shatteredpixeldungeon.items.guns.Ammo.class ))
			//(the plain round of a calibre has no more to its name)
			if (a.getClass().getSuperclass() != com.shatteredpixel.shatteredpixeldungeon.items.guns.Ammo.class) key = "rounds";
		if (key == null) return;
		next = now + REST;
		once( key );
	}

	//opens once what he says has been read, and not over another window or a raised gun
	public static void after( String key, int frames ){
		after( key, () -> GameScene.show( new WndGuide( key, frames ) ) );
	}

	private static final float LONGEST = 10;

	public static void after( String key, Callback open ){
		if (read.add( Dungeon.seed + key )) after( key, false, open );
	}

	//calm: only once nobody is in sight, and until then he is left alone
	private static void after( String key, boolean calm, Callback open ){
		Game.runOnRenderThread( () -> {
			if (!(Game.scene() instanceof GameScene)){
				waits.remove( key );
				return;
			}
			Game.scene().add( new Gizmo(){
				private float t = 0;
				//(he goes elsewhere before it opened: the next time)
				@Override
				public void destroy() {
					super.destroy();
					if (calm) waits.remove( key );
				}
				@Override
				public void update() {
					super.update();
					Hero hero = Dungeon.hero;
					if (hero == null || !hero.isAlive()){
						killAndErase();
						if (calm) waits.remove( key );
						else read.remove( Dungeon.seed + key );
						return;
					}
					if (calm && t < SPEECH && (GameScene.showingWindow() || CellSelector.rightHeld() || !hero.ready || hero.visibleEnemies() > 0)){
						t = SPEECH - .4f;
						return;
					}
					t += Game.elapsed;
					if (t < LONGEST && !InputHold.on() && !GameScene.showingWindow()){
						hero.interrupt();
						Game.scene().add( new InputHold() );
					}
					if (t < SPEECH || !hero.ready || CellSelector.rightHeld() || GameScene.showingWindow()) return;
					killAndErase();
					if (calm) waits.remove( key );
					open.call();
				}
			} );
		} );
	}

	//around again after resting on the last picture for a moment
	@Override
	public void update() {
		super.update();
		time += Game.elapsed;
		int f = (int)(time * fps);
		if (f >= frames + fps){
			time = 0;
			f = 0;
		}
		f = Math.min( f, frames - 1 );
		film.frame( f % COLUMNS * FRAME_W, f / COLUMNS * FRAME_H, FRAME_W, FRAME_H );
	}
}
