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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hush;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roll;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.guns.MagGun;
import com.shatteredpixel.shatteredpixeldungeon.items.guns.TestGrenade;
import com.shatteredpixel.shatteredpixeldungeon.items.guns.TestGun;
import com.shatteredpixel.shatteredpixeldungeon.levels.RangeLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrialLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GrenadeAim;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.input.GameAction;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;

import java.util.ArrayList;

public class PhoneControls extends Group {

	public static boolean on(){
		return !DeviceCompat.isDesktop();
	}

	public static int fit( int mouse, int thumb ){ return on() ? thumb : mouse; }

	public static boolean up(){
		return on() && PixelScene.uiCamera != null && PixelScene.uiCamera.height > PixelScene.uiCamera.width;
	}

	//a window's width: for a mouse, for a thumb; no more than the screen has upright
	public static int wide( int mouse, int thumb ){ return on() ? Math.min( thumb, (int) PixelScene.uiCamera.width - 20 ) : mouse; }

	private static final int UP_BIG = 45, UP_EDGE = 5, UP_FOOT = 6, UP_ROW = 22;

	private static final int BIG = 43, MID = 26;
	//how far they reach in from either side
	public static final int SIDE = 88;
	private static final int EDGE = 0xFF45494B, FACE = 0xE01E2223, EDGE_ON = 0xFFCBC6B4, FACE_ON = 0xD95C6365, NAME = 0xB7B3A7;
	private static final String SHEET = "interfaces/phone_pad.png", TOOLS = "interfaces/toolbar.png";
	//how far a thumb goes off a button that is pulled before it means something
	private static final float PULL = 13, CELL = 7;
	//the thumb going down with the recoil: the sight goes this much farther than it, the more the farther it has gone (as on the page)
	private static final float GAIN = 1.3f, GROWS = 35;
	private static final float LONG = 0.5f, TAP = 0.25f;

	private static PhoneControls instance = null;

	private final ArrayList<Key> keys = new ArrayList<>();
	private final Key aim, fire, wait, hush, bag, load, roll, guard, nade, part;
	private final GunKey[] guns = new GunKey[3];

	//the free edges of the screen (a camera hole)
	private final float leftIn, rightIn, bottomIn;

	public PhoneControls( RectF insets ){
		super();
		camera = PixelScene.uiCamera;
		instance = this;
		leftIn = insets.left;
		rightIn = insets.right;
		bottomIn = insets.bottom;
		final float w = PixelScene.uiCamera.width - rightIn, h = PixelScene.uiCamera.height, l = leftIn;

		keys.add( aim = new Aim() );
		aim.setRect( l + 13, h - 13 - BIG, BIG, BIG );
		keys.add( wait = new Key( new Image( TOOLS, 176, 0, 16, 16 ), "wait" ){
			private float t = -1;
			@Override
			void down(){ t = 0; }
			@Override
			void held(){
				if (t < 0 || (t += Game.elapsed) < LONG) return;
				t = -1;
				Toolbar.waits( true );
			}
			@Override
			void up( boolean off ){
				if (t >= 0 && !off) Toolbar.waits( false );
				t = -1;
			}
		} );
		keys.add( hush = new Key( new Image( "interfaces/hush.png" ), "hush" ){
			@Override
			void down(){
				lowers();
				Hush hush = Hush.of();
				if (hush != null && Dungeon.hero.ready && Dungeon.hero.isAlive()) hush.start();
			}
			@Override
			void looks(){
				Hush h = Hush.of();
				shows( h != null && Dungeon.hero.isAlive() );
				if (h == null) return;
				count( h.ready() ? "" : Integer.toString( h.left() > 0 ? h.left() : h.rest() ) );
				lit( h.left() > 0 );
				dim( h.left() <= 0 && h.rest() > 0 );
			}
		} );
		keys.add( bag = new Key( new Image( TOOLS, 160, 0, 16, 16 ), "bag" ){
			@Override
			void up( boolean off ){
				if (off) return;
				lowers();
				Toolbar.openBag();
			}
		} );

		keys.add( fire = new Fire() );
		fire.setRect( w - 13 - BIG, h - 13 - BIG, BIG, BIG );
		keys.add( nade = new Nade() );
		nade.setRect( w - 60 - MID, h - 71 - MID, MID, MID );
		keys.add( load = new Key( new Image( SHEET, 24, 0, 9, 12 ), "load" ){
			@Override
			void down(){ MagGun.quickReload( Dungeon.hero ); }
			@Override
			void looks(){
				boolean any = false;
				if (calmNow) for (TestGun g : Dungeon.hero.belongings.guns) any |= g instanceof MagGun;
				shows( calmNow ? any : armed() && Dungeon.hero.belongings.gunInHand() instanceof MagGun );
			}
		} );
		keys.add( roll = new Rolls() );
		roll.setRect( w - 31 - MID, h - 60 - MID, MID, MID );
		keys.add( guard = new Guard() );
		guard.setRect( w - 2 - MID, h - 60 - MID, MID, MID );
		keys.add( part = new Part() );
		part.setRect( w - 2 - PART_W, h - 89 - PART_H, PART_W, PART_H );
		for (Key k : keys) add( k );

		float x = barLeft( w, l );
		int each = (int) (between( w, l ) - 2) / 3;
		for (int i = 0; i < guns.length; i++){
			keys.add( guns[i] = new GunKey( i ) );
			add( guns[i] );
			if (up()) guns[i].setRect( (int) (l + w - 3 * each - 2) / 2 + i * (each + 1), h - bottomIn - UP_FOOT - UP_ROW, each, UP_ROW );
			else guns[i].setRect( x + i * (GUN_W + 1), h - 3 - BAR_H, GUN_W, BAR_H );
		}
		for (Key k : keys) k.looks();
		place();
	}

	private static final int CALM = 30;
	private boolean calmNow;
	//how many of them stand there now
	private int row;

	static boolean calm(){
		return Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.HideoutLevel && !com.shatteredpixel.shatteredpixeldungeon.levels.HideoutLevel.atRange();
	}

	private void place(){
		float w = PixelScene.uiCamera.width - rightIn, h = PixelScene.uiCamera.height, l = leftIn;
		if (calmNow = calm()){
			int n = 0;
			for (Key k : new Key[]{ bag, wait, hush, load }) if (k.area.active) n++;
			float x = up() ? (int) (l + w - n * (CALM + 4) + 4) / 2 : l + 10;
			if (up()) h -= bottomIn;
			row = 0;
			for (Key k : new Key[]{ bag, wait, hush, load }){
				if (!k.area.active) continue;
				k.setRect( x, h - 10 - CALM, CALM, CALM );
				x += CALM + 4;
				row++;
			}
		} else if (up()){
			float b = h - bottomIn - UP_FOOT - UP_BIG, r1 = b - 4 - MID, r2 = r1 - 3 - MID;
			aim.setRect( l + UP_EDGE, b, UP_BIG, UP_BIG );
			fire.setRect( w - UP_EDGE - UP_BIG, b, UP_BIG, UP_BIG );
			bag.setRect( l + UP_EDGE, r1, MID, MID );
			wait.setRect( l + UP_EDGE + MID + 3, r1, MID, MID );
			hush.setRect( l + UP_EDGE, r2, MID, MID );
			load.setRect( w - UP_EDGE - MID, r1, MID, MID );
			roll.setRect( w - UP_EDGE - 2 * MID - 3, r1, MID, MID );
			guard.setRect( w - UP_EDGE - MID, r2, MID, MID );
			nade.setRect( w - UP_EDGE - 2 * MID - 3, r2, MID, MID );
			part.setRect( w - UP_EDGE - PART_W, r2 - 3 - PART_H, PART_W, PART_H );
		} else {
			wait.setRect( l + 61, h - 13 - MID, MID, MID );
			hush.setRect( w - 60 - MID, h - 42 - MID, MID, MID );
			bag.setRect( l + 61, h - 42 - MID, MID, MID );
			load.setRect( w - 60 - MID, h - 13 - MID, MID, MID );
		}
	}

	//---- the row at the bottom: his guns, then the first four quickslots (Toolbar)

	static final int GUN_W = 30, BAR_H = 26, SLOTS = 4, SLOT_W = 24;

	private static float barLeft( float right, float left ){
		int w = 3 * (GUN_W + 1) + 2 + SLOTS * SLOT_W;
		return (int) Math.max( left + 61 + MID + 1, Math.min( right - 87 - w, (left + right - w) / 2 ) );
	}

	//(upright) the room between the two big ones
	private static float between( float right, float left ){ return right - left - 2 * (UP_EDGE + UP_BIG + 2); }

	//where the quickslots are: x, y, width, height
	static float[] slot( int i, RectF insets ){
		float w = PixelScene.uiCamera.width - insets.right, h = PixelScene.uiCamera.height, l = insets.left;
		if (!up()) return new float[]{ barLeft( w, l ) + 3 * (GUN_W + 1) + 2 + i * SLOT_W, h - 29, SLOT_W, BAR_H };
		int each = (int) between( w, l ) / SLOTS;
		return new float[]{ (int) (l + w - SLOTS * each) / 2 + i * each, h - insets.bottom - UP_FOOT - 2 * UP_ROW - 1, each, UP_ROW };
	}

	//(upright) the upper end of all the buttons that are always there
	private static float upTop(){
		float b = PixelScene.uiCamera.height - (instance == null ? 0 : instance.bottomIn);
		return calm() ? b - 10 - CALM : b - UP_FOOT - UP_BIG - 4 - 2 * MID - 3;
	}

	//how much of the screen they cover from below, and (upright) how far the middle of what they leave free lies above the middle of the screen
	public static float covered(){ return up() ? PixelScene.uiCamera.height - upTop() : 29; }
	public static float raised( float top ){ return up() ? Math.max( 0, PixelScene.uiCamera.height / 2f - (top + 30 + upTop()) / 2f ) : 0; }

	//the left end of the free middle, its right end, and the top of the right thumb's buttons
	public static float textLeft(){ return up() ? UP_EDGE + (instance == null ? 0 : instance.leftIn) : instance == null ? 0 : instance.leftIn + (instance.calmNow ? 10 + instance.row * (CALM + 4) : 61 + MID + 4); }
	public static float textRight(){ return PixelScene.uiCamera.width - (instance == null ? 0 : instance.rightIn) - (up() ? Tag.SIZE + 4 : 90); }
	public static float textBottom(){ return up() ? tagsBottom() : PixelScene.uiCamera.height - 29; }
	public static float tagsBottom(){ return up() ? upTop() - (calm() ? 2 : 3 + PART_H) : PixelScene.uiCamera.height - 89 - PART_H; }

	//a thumb on one of them
	public static boolean held(){
		if (instance != null) for (Key k : instance.keys) if (k.area.its != null) return true;
		return false;
	}

	public static PointF bagAt(){
		return instance == null ? null : new PointF( instance.bag.centerX(), instance.bag.centerY() );
	}

	@Override
	public synchronized void update(){
		super.update();
		if (Dungeon.hero == null || Dungeon.level == null) return;
		//(a window over it, or a scene played on the map: whatever was held is let go of)
		if (GameScene.interfaceBlockingHero() || !visible || !Dungeon.hero.isAlive()){
			for (Key k : keys) k.area.drop();
		}
		//(the inventory takes the whole screen)
		boolean bag = com.shatteredpixel.shatteredpixeldungeon.windows.WndBag.INSTANCE != null;
		if (calmNow != calm()){
			place();
			Toolbar.updateLayout();
			GameScene.layoutTags();
		}
		for (Key k : keys){
			k.looks();
			if (bag || calmNow && k != this.bag && k != wait && k != hush && k != load) k.shows( false );
			if (k.area.its != null) k.held();
		}
		//(one more or less of them: they close up)
		int n = 0;
		if (calmNow && !bag) for (Key k : new Key[]{ this.bag, wait, hush, load }) if (k.area.active) n++;
		if (n > 0 && n != row){
			place();
			GameScene.layoutTags();
		}
		//(what is told would show through it)
		GameScene.tells( !bag );
		if (bag) for (Key k : new Key[]{ wait, this.bag }) k.visible = false;
		else for (Key k : new Key[]{ wait, this.bag }) k.shows( true );
		back();
	}

	@Override
	public synchronized void destroy(){
		super.destroy();
		RollIndicator.pull( false, 0 );
		WatchIndicator.pull = null;
		if (instance == this) instance = null;
	}

	//with a gun on him, where it may be used
	private static boolean armed(){
		if (Dungeon.level.noGuns()) return false;
		for (TestGun g : Dungeon.hero.belongings.guns) if (g != null) return true;
		return false;
	}

	//---- one finger, from its press to its lifting, whatever the others do

	private class Area extends PointerArea {

		private final Runnable down, move;
		private final java.util.function.Consumer<Boolean> up;
		PointerEvent its = null;
		//where it went down, and since then (pixels of the interface)
		final PointF from = new PointF(), off = new PointF(), was = new PointF();

		Area( Runnable down, Runnable move, java.util.function.Consumer<Boolean> up ){
			super( 0, 0, 0, 0 );
			this.down = down;
			this.move = move;
			this.up = up;
		}

		//(let go of without its doing anything)
		void drop(){
			if (its == null) return;
			its = null;
			up.accept( true );
		}

		private void at(){
			float z = PixelScene.uiCamera.zoom;
			off.set( (its.current.x - from.x) / z, (its.current.y - from.y) / z );
		}

		@Override
		public boolean onSignal( PointerEvent e ){
			if (e == null){
				if (its != null){
					at();
					if (off.x != was.x || off.y != was.y){
						move.run();
						was.set( off );
					}
				}
				return false;
			}
			if (e == its){
				if (e.type == PointerEvent.Type.DOWN) return true;
				at();
				if (off.x != was.x || off.y != was.y){
					move.run();
					was.set( off );
				}
				its = null;
				up.accept( e.type != PointerEvent.Type.UP );
				return true;
			}
			if (e.type != PointerEvent.Type.DOWN || !isActive() || !PhoneControls.this.visible || GameScene.interfaceHidden()) return false;
			if (!overlapsScreenPoint( (int) e.current.x, (int) e.current.y )) return false;
			if (its != null || GameScene.interfaceBlockingHero()) return true;
			its = e;
			from.set( e.current );
			off.set( 0, 0 );
			was.set( 0, 0 );
			down.run();
			return true;
		}
	}

	private class Key extends Component {

		protected final Image icon;
		private final RenderedTextBlock name, count;
		private final ColorBlock edge, face;
		final Area area;
		private String counted = "";

		Key( Image icon, String key ){
			super();
			add( edge = new ColorBlock( 1, 1, 0xFFFFFFFF ) );
			add( face = new ColorBlock( 1, 1, 0xFFFFFFFF ) );
			this.icon = icon;
			if (icon != null) add( icon );
			name = key == null ? null : PixelScene.renderTextBlock( Messages.get( PhoneControls.class, key ), 5 );
			if (name != null){
				name.hardlight( NAME );
				add( name );
			}
			add( count = PixelScene.renderTextBlock( "", 6 ) );
			count.hardlight( 0xFFDD66 );
			add( area = new Area( this::press, this::move, this::lift ) );
			colour( false );
		}

		private void press(){
			colour( true );
			down();
		}

		private void lift( boolean off ){
			colour( false );
			up( off );
		}

		protected void colour( boolean on ){
			tint( edge, on ? EDGE_ON : EDGE );
			tint( face, on ? FACE_ON : FACE );
		}

		private void tint( ColorBlock b, int argb ){
			b.hardlight( argb & 0xFFFFFF );
			b.alpha( (argb >>> 24) / 255f );
		}

		void down(){}
		void move(){}
		//every frame while it is held
		void held(){}
		//(off: by something else than the finger)
		void up( boolean off ){}
		//every frame: is it there, what does it show
		void looks(){}

		void shows( boolean yes ){
			if (!yes) area.drop();
			visible = active = area.active = yes;
		}

		void lit( boolean yes ){
			if (area.its == null) colour( yes );
		}

		void dim( boolean yes ){
			if (icon != null) icon.alpha( yes ? 0.4f : 1f );
		}

		void count( String n ){
			if (n.equals( counted )) return;
			count.text( counted = n );
			layout();
		}

		//the thumb is this far off the button, or 0 while it is on it
		float pulled(){
			float d = area.off.length();
			return d < PULL ? 0 : d;
		}

		@Override
		protected void layout(){
			super.layout();
			edge.x = x;
			edge.y = y;
			edge.size( width, height );
			face.x = x + 1;
			face.y = y + 1;
			face.size( width - 2, height - 2 );
			//(the edge is only a line: seen through the face it would be a second one)
			area.x = x - 1;
			area.y = y - 1;
			area.width = width + 2;
			area.height = height + 2;
			float under = name == null ? 0 : name.height() + 1;
			if (icon != null){
				icon.x = x + (width - icon.width()) / 2f;
				icon.y = y + (height - under - icon.height()) / 2f;
				PixelScene.align( icon );
			}
			if (name != null){
				name.setPos( x + (width - name.width()) / 2f, y + height - name.height() - 1 );
				PixelScene.align( name );
			}
			count.setPos( x + width - count.width() - 2, y + 1 );
			PixelScene.align( count );
		}
	}

	private static Image twice( Image i ){
		i.scale.set( 2 );
		return i;
	}

	//---- the left thumb

	//the gun stays up without the thumb: a tap instead of a hold
	private boolean stays = false;

	//(what he does otherwise than shoot brings it down)
	private void lowers(){
		if (!stays) return;
		stays = false;
		if (GameScene.thumbs() != null) GameScene.thumbs().lower();
	}

	public static boolean aimAt( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob ){
		if (instance == null || !instance.visible || GameScene.thumbs() == null || CellSelector.rightHeld() || GameScene.picking() || GameScene.interfaceBlockingHero() || !Dungeon.hero.isAlive() || !armed()
				|| mob.alignment != com.shatteredpixel.shatteredpixeldungeon.actors.Char.Alignment.ENEMY || !mob.isAlive() || !com.shatteredpixel.shatteredpixeldungeon.actors.Eyes.spots( mob )) return false;
		//(beside him, and not a round in his guns: his fists, as ever)
		if (Dungeon.level.distance( Dungeon.hero.pos, mob.pos ) <= 1){
			boolean any = false;
			for (TestGun g : Dungeon.hero.belongings.guns) any |= g != null && g.loaded() > 0;
			if (!any) return false;
		}
		//(on his way somewhere: he stops)
		if (!Dungeon.hero.ready) GameScene.cancel();
		GameScene.thumbs().raise( mob );
		instance.stays = CellSelector.rightHeld();
		return true;
	}

	//the gun comes down, however it was raised
	public static void down(){
		if (instance != null) instance.stays = false;
		if (GameScene.thumbs() != null) GameScene.thumbs().lower();
	}

	private class Aim extends Key {

		private float t = 0;
		private boolean ends = false;

		Aim(){ super( twice( new Image( SHEET, 0, 0, 11, 11 ) ), "aim" ); }

		@Override
		void down(){
			t = 0;
			ends = stays && CellSelector.rightHeld();
			stays = false;
			if (!ends) GameScene.thumbs().raise();
		}

		@Override
		void held(){ t += Game.elapsed; }

		@Override
		void up( boolean off ){
			CellSelector to = GameScene.thumbs();
			if (to == null) return;
			stays = !off && !ends && t < TAP && CellSelector.rightHeld();
			if (!stays) to.lower();
		}

		@Override
		void looks(){
			shows( armed() );
			//(brought down by something else, say a box he went through)
			if (!CellSelector.rightHeld()) stays = false;
			else if (stays && !visible) lowers();
			lit( stays );
		}
	}

	//where on whoever he aims at the sight takes hold (CellSelector.holdOn): there while the gun is up
	private static final int PART_W = 55, PART_H = 16;

	private class Part extends Key {

		private final RenderedTextBlock[] names = new RenderedTextBlock[2];
		private final ColorBlock is;

		Part(){
			super( null, null );
			add( is = new ColorBlock( 1, 1, 0xFF5C6365 ) );
			for (int i = 0; i < 2; i++) add( names[i] = PixelScene.renderTextBlock( Messages.get( PhoneControls.class, i == 0 ? "head" : "body" ), 6 ) );
		}

		@Override
		void down(){
			com.shatteredpixel.shatteredpixeldungeon.SPDSettings.aimHead( !com.shatteredpixel.shatteredpixeldungeon.SPDSettings.aimHead() );
			layout();
		}

		@Override
		void looks(){
			boolean was = visible;
			shows( armed() && CellSelector.rightHeld() );
			if (visible && !was || head != com.shatteredpixel.shatteredpixeldungeon.SPDSettings.aimHead()) layout();
		}

		@Override
		protected void colour( boolean on ){ super.colour( false ); }

		private boolean head;

		@Override
		protected void layout(){
			super.layout();
			if (names == null || names[1] == null) return;
			head = com.shatteredpixel.shatteredpixeldungeon.SPDSettings.aimHead();
			float half = (width - 4) / 2f;
			is.x = x + 2 + (head ? 0 : half);
			is.y = y + 2;
			is.size( half, height - 4 );
			for (int i = 0; i < 2; i++){
				names[i].hardlight( head == (i == 0) ? 0xFFFFFF : NAME );
				names[i].setPos( x + 2 + half * i + (half - names[i].width()) / 2f, y + (height - names[i].height()) / 2f );
				PixelScene.align( names[i] );
			}
		}
	}

	//---- the right thumb

	private class Fire extends Key {

		Fire(){ super( twice( new Image( SHEET, 12, 0, 10, 13 ) ), "fire" ); }

		@Override
		void down(){ GameScene.thumbs().trigger( true ); }

		@Override
		void move(){
			float k = GAIN * (1 + Math.min( 1, area.off.length() / GROWS )), z = PixelScene.uiCamera.zoom;
			GameScene.thumbs().steer( (area.off.x - area.was.x) * z, (area.off.y - area.was.y) * z, k );
		}

		@Override
		void up( boolean off ){
			if (GameScene.thumbs() != null) GameScene.thumbs().trigger( false );
		}

		@Override
		void looks(){ shows( armed() ); }
	}

	//the step (a difference of cells) a pull points to
	private static int step( float dx, float dy ){
		double a = Math.round( Math.atan2( dy, dx ) / (Math.PI / 4) ) * Math.PI / 4;
		return (int) Math.round( Math.cos( a ) ) + Dungeon.level.width() * (int) Math.round( Math.sin( a ) );
	}

	private class Rolls extends Key {

		private boolean asks = false, far = false;

		Rolls(){ super( new Image( "interfaces/roll.png" ), "roll" ); }

		@Override
		void down(){
			lowers();
			asks = Dungeon.hero.ready && Roll.allowed( Dungeon.hero ) && Roll.rest() == 0;
			far = false;
			if (asks) RollIndicator.pull( true, 0 );
		}

		@Override
		void move(){
			if (!asks) return;
			if (pulled() > 0) far = true;
			RollIndicator.pull( true, pulled() > 0 ? step( area.off.x, area.off.y ) : 0 );
		}

		@Override
		void up( boolean off ){
			RollIndicator.pull( false, 0 );
			if (!asks || off) return;
			asks = false;
			if (pulled() > 0) RollIndicator.go( step( area.off.x, area.off.y ) );
			//(only tapped: the cells are lit and one of them is tapped, as with its key)
			else if (!far) RollIndicator.asks();
		}

		@Override
		void looks(){
			shows( Roll.allowed( Dungeon.hero ) );
			int rest = Roll.rest();
			count( rest == 0 ? "" : Integer.toString( rest ) );
			dim( rest > 0 );
		}
	}

	private class Guard extends Key {

		private boolean asks = false, far = false, again = false;

		Guard(){ super( new Image( "interfaces/watch.png" ), "guard" ); }

		@Override
		void down(){
			lowers();
			TestGun gun = WatchIndicator.gun();
			far = false;
			again = TestGun.asksWatch();
			if (gun == null || !Dungeon.hero.ready){
				asks = false;
				return;
			}
			if (!again) gun.execute( Dungeon.hero, TestGun.AC_WATCH );
			asks = TestGun.asksWatch();
		}

		@Override
		void move(){
			if (!asks) return;
			if (pulled() > 0) far = true;
			WatchIndicator.pull = pulled() > 0 ? area.off.clone() : null;
		}

		@Override
		void up( boolean off ){
			if (!asks) return;
			asks = false;
			TestGun gun = WatchIndicator.gun();
			if (off || pulled() == 0 && far){
				WatchIndicator.pull = null;
				if (TestGun.asksWatch()) GameScene.cancelCellSelector();
			} else if (gun != null && TestGun.asksWatch() && (pulled() > 0 || again)){
				float[] to = com.shatteredpixel.shatteredpixeldungeon.actors.Tactics.wouldWatch();
				WatchIndicator.pull = null;
				GameScene.cancelCellSelector();
				gun.watch( to[0], to[1] );
			}
		}

		@Override
		void looks(){
			shows( WatchIndicator.gun() != null );
			lit( com.shatteredpixel.shatteredpixeldungeon.actors.Tactics.watching() );
		}
	}

	//---- the grenade: of the kind it shows; tapped, the next kind he has

	//thrown: the view goes back to him once it has come down
	private boolean thrown = false;

	private void back(){
		if (!thrown || GameScene.thumbs().listener instanceof GrenadeAim) return;
		thrown = false;
		if (Dungeon.hero.sprite != null) Camera.main.panFollow( Dungeon.hero.sprite, 5f );
	}

	private class Nade extends Key {

		private TestGrenade now = null;
		private ItemSprite picture = null;
		private float look = 0;
		private boolean far = false;
		private PointerEvent hand = null;

		Nade(){ super( null, "nade" ); }

		@Override
		void looks(){
			if (area.its == null && (look -= Game.elapsed) <= 0){
				look = 0.2f;
				ArrayList<TestGrenade> all = Dungeon.hero.belongings.getAllItems( TestGrenade.class );
				TestGrenade is = null;
				int n = 0;
				for (TestGrenade g : all) if (now != null && g.kind() == now.kind()){
					if (is == null) is = g;
					n++;
				}
				if (is == null && !all.isEmpty()){
					is = all.get( 0 );
					for (TestGrenade g : all) if (g.kind() == is.kind()) n++;
				}
				set( is );
				count( n > 1 ? Integer.toString( n ) : "" );
			}
			shows( now != null && !Dungeon.level.noGuns() );
		}

		private void set( TestGrenade g ){
			boolean same = g != null && now != null && g.kind() == now.kind();
			now = g;
			if (same) return;
			if (picture != null) picture.killAndErase();
			picture = null;
			if (g == null) return;
			add( picture = new ItemSprite( g ) );
			layout();
		}

		@Override
		protected void layout(){
			super.layout();
			if (picture == null) return;
			picture.x = x + (width - picture.width()) / 2f;
			picture.y = y + 1;
			PixelScene.align( picture );
		}

		@Override
		void down(){
			far = false;
			hand = null;
			lowers();
			if (now == null || !Dungeon.hero.ready) return;
			now.execute( Dungeon.hero, TestGrenade.AC_THROW );
			if (aims() != null) hand = new PointerEvent( 0, 0, 90, PointerEvent.Type.DOWN, PointerEvent.LEFT );
		}

		private GrenadeAim aims(){
			CellSelector to = GameScene.thumbs();
			return to != null && to.listener instanceof GrenadeAim ? (GrenadeAim) to.listener : null;
		}

		//(every frame: the view goes along, and he throws at a place on the map)
		@Override
		void held(){
			GrenadeAim a = aims();
			if (hand == null || a == null) return;
			float d = pulled();
			if (d > 0) far = true;
			if (!far) return;
			PointF me = DungeonTilemap.tileCenterToWorld( Dungeon.hero.pos ), at = me.clone();
			if (d > 0){
				float cells = Math.max( 1, Math.min( now.reach(), 1 + (d - PULL) / CELL ) ) * DungeonTilemap.SIZE, l = area.off.length();
				at.offset( area.off.x / l * cells, area.off.y / l * cells );
			}
			Camera.main.panTo( new PointF( (me.x + at.x) / 2, (me.y + at.y) / 2 ), 6f );
			Point p = Camera.main.cameraToScreen( at.x, at.y );
			hand.current.set( p.x, p.y );
			if (a.holding()) a.drag( hand );
			else a.press( Dungeon.hero.pos, hand );
		}

		@Override
		void up( boolean off ){
			GrenadeAim a = aims();
			PointerEvent h = hand;
			hand = null;
			if (h == null || a == null) return;
			if (off || far && pulled() == 0){
				thrown = true;
				if (a.holding()){
					Point p = Camera.main.cameraToScreen( DungeonTilemap.tileCenterToWorld( Dungeon.hero.pos ).x, DungeonTilemap.tileCenterToWorld( Dungeon.hero.pos ).y );
					h.current.set( p.x, p.y );
					a.release( h );
				}
				GameScene.cancelCellSelector();
			} else if (far){
				thrown = true;
				a.release( h.up() );
				if (!a.busy()) GameScene.cancelCellSelector();
			} else {
				GameScene.cancelCellSelector();
				next();
			}
		}

		private void next(){
			TestGrenade first = null, after = null;
			for (TestGrenade g : Dungeon.hero.belongings.getAllItems( TestGrenade.class )){
				if (g.kind() == now.kind()) continue;
				if (first == null || g.kind().ordinal() < first.kind().ordinal()) first = g;
				if (g.kind().ordinal() > now.kind().ordinal() && (after == null || g.kind().ordinal() < after.kind().ordinal())) after = g;
			}
			look = 0;
			if (first != null) set( after != null ? after : first );
			//(there is only this kind: how it is done)
			else com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i( Messages.get( PhoneControls.class, "pull" ) );
		}
	}

	//---- his guns

	private class GunKey extends Key {

		private final int slot;
		private TestGun shown = null;
		private Image picture = null;
		private int state = 0;

		GunKey( int slot ){
			super( null, null );
			this.slot = slot;
		}

		@Override
		void down(){
			if (Dungeon.hero.ready) TestGun.drawFrom( Dungeon.hero, slot );
		}

		@Override
		void looks(){
			Belongings b = Dungeon.hero.belongings;
			TestGun gun = b.guns[slot];
			boolean any = false;
			for (TestGun g : b.guns) any |= g != null;
			shows( any );
			lit( gun != null && b.gunInHand() == gun );
			int now = 0;
			if (gun != null) for (int i = 0; i < com.shatteredpixel.shatteredpixeldungeon.items.guns.GunPart.PLACES; i++) now = now * 31 + System.identityHashCode( gun.part( i ) );
			if (gun instanceof MagGun) now = now * 31 + System.identityHashCode( ((MagGun) gun).mag );
			if (gun == shown && now == state) return;
			shown = gun;
			state = now;
			if (picture != null) picture.killAndErase();
			picture = null;
			if (gun == null) return;
			picture = gun.wornIcon();
			float k = Math.min( 1, Math.min( (width - 4) / picture.width(), (height - 6) / picture.height() ) );
			picture.scale.set( picture.scale.x * k );
			add( picture );
			layout();
		}

		@Override
		protected void layout(){
			super.layout();
			if (picture == null) return;
			picture.x = x + (width - picture.width()) / 2f;
			picture.y = y + (height - picture.height()) / 2f;
			PixelScene.align( picture );
		}
	}
}
