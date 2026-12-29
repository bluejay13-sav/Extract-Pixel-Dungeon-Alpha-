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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.gear.Rucksack;
import com.shatteredpixel.shatteredpixeldungeon.items.guns.TestGun;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.GearSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventorySlot;
import com.shatteredpixel.shatteredpixeldungeon.ui.LoadGauge;
import com.shatteredpixel.shatteredpixeldungeon.ui.PhoneControls;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.RimPatch;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Group;
import com.watabou.noosa.PointerArea;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;

import java.util.ArrayList;

class BagTouch {

	static boolean on(){ return PhoneControls.on(); }

	static final int BOX = 1, PACK = 2;

	static String word( String key, Object... args ){ return Messages.get( BagTouch.class, key, args ); }

	//---- the names over the right frame

	static class Tabs extends Group {

		private final WndBag main;
		private final int left, right, only;
		private String shown = "";

		//only: the one it is the name of, where all stand side by side; 0: a tab for each
		Tabs( WndBag main, int left, int right, int only ){
			this.main = main;
			this.only = only;
			this.left = left;
			this.right = right;
			fill();
		}

		@Override
		public synchronized void update(){
			super.update();
			fill();
		}

		private void fill(){
			ArrayList<Integer> tabs = main.tabs();
			if (only != 0) tabs.removeIf( t -> t != only );
			if (tabs.isEmpty()) return;
			StringBuilder now = new StringBuilder();
			for (int t : tabs) now.append( t ).append( main.tabName( t ) ).append( t == main.tabNow() ? "*" : " " );
			if (now.toString().equals( shown )) return;
			shown = now.toString();
			for (com.watabou.noosa.Gizmo g : members.toArray( new com.watabou.noosa.Gizmo[0] )) if (g != null) g.destroy();
			clear();
			if (tabs.size() == 1){
				RenderedTextBlock t = RimPatch.label( this, main.tabName( tabs.get( 0 ) ), 0, 0, RimPatch.TEXT );
				t.setPos( left + 1, -3 + (12 - t.height()) / 2f );
				PixelScene.align( t );
				return;
			}
			float room = (right - left - 13f) / tabs.size(), x = left - 3;
			for (final int tab : tabs){
				boolean is = tab == main.tabNow();
				RenderedTextBlock t = RimPatch.label( this, main.tabName( tab ), 0, 0, is ? RimPatch.BRIGHT : RimPatch.LABEL );
				String s = t.text();
				while (t.width() > room - 8 && s.length() > 1) t.text( (s = s.substring( 0, s.length() - 1 ).trim()) + "…" );
				float w = Math.min( room, t.width() + 14 );
				remove( t );
				RimPatch.block( this, x, -5, w, 14, is ? 0xFF3A4143 : 0xFF17191A );
				if (is) RimPatch.block( this, x, 8, w, 1, 0xFFB9B49A );
				add( t );
				t.setPos( x + (w - t.width()) / 2f, -4 + (12 - t.height()) / 2f );
				PixelScene.align( t );
				add( new PointerArea( x, -8, w, 20 ){
					@Override
					protected void onPointerDown( PointerEvent event ){ if (!main.dragging()) main.turnTo( tab ); }
				} );
				spots.add( new float[]{ tab, x, w } );
				x += w + 1;
			}
		}

		@Override
		public synchronized void clear(){
			super.clear();
			spots.clear();
		}

		private final ArrayList<float[]> spots = new ArrayList<>();

		//the tab at this point of the screen, or -1
		int at( PointF screen ){
			if (!isVisible()) return -1;
			PointF p = camera().screenToCamera( (int) screen.x, (int) screen.y );
			for (float[] s : spots) if (p.x >= s[1] && p.x < s[1] + s[2] && p.y >= -8 && p.y < 12) return (int) s[0];
			return -1;
		}
	}

	//words written at 0, 0 and moved to where they stand
	private static class Told extends Group {
		void to( float x, float y ){
			for (com.watabou.noosa.Gizmo g : members.toArray( new com.watabou.noosa.Gizmo[0] )){
				if (g instanceof RenderedTextBlock){
					((RenderedTextBlock) g).setPos( x + ((RenderedTextBlock) g).left(), y + ((RenderedTextBlock) g).top() );
					PixelScene.align( (RenderedTextBlock) g );
				} else if (g instanceof com.watabou.noosa.Visual){
					((com.watabou.noosa.Visual) g).x += x;
					((com.watabou.noosa.Visual) g).y += y;
				}
			}
		}
	}

	//---- a thing was tapped: its name, its weight, and what can be done with it, beside it

	static class Card extends Group {

		private static final int W = 128, BUTTON = 22, MARGIN = 5, LINE = 9;
		final Item item;

		Card( final WndBag main, final Item item, final GridPane pane, InventorySlot slot, final Runnable open ){
			this.item = item;
			camera = PixelScene.uiCamera;

			final PointerArea ground = new PointerArea( 0, 0, 0, 0 );
			add( ground );
			final boolean dealt = main.dealing(), his = pane == null || WndBag.withHero( pane.box() );
			ArrayList<GearSheet.Flat> all = new ArrayList<>();
			String send = main.sendWord( item, pane );
			final String use = main.alone() ? main.useOf( item ) : null;
			if (use != null) all.add( new GearSheet.Flat( item.actionName( use, Dungeon.hero ), true, () -> main.use( item, use ) ) );
			else if (send != null) all.add( new GearSheet.Flat( send, true, () -> main.sendTapped( item, pane ) ) );
			if (open != null) all.add( new GearSheet.Flat( word( WndBag.openPack == item ? "close" : "open" ), false, () -> { main.closeCard(); open.run(); } ) );
			if (!dealt){
				if (item instanceof TestGun) all.add( new GearSheet.Flat( word( "parts" ), false, () -> { main.closeCard(); main.look( item ); } ) );
				for (final String a : WndUseItem.actionsOf( item )){
					if (a.equals( Item.AC_DROP ) || a.equals( Item.AC_THROW ) || a.equals( EquipableItem.AC_EQUIP ) || a.equals( EquipableItem.AC_UNEQUIP ) || a.equals( TestGun.AC_WEAR ) || a.equals( TestGun.AC_OFF )
							|| open != null && a.equals( Rucksack.AC_OPEN ) || a.equals( use )) continue;
					all.add( new GearSheet.Flat( item.actionName( a, Dungeon.hero ), false, () -> main.use( item, a ) ) );
				}
				final int kept = Dungeon.quickslot.getSlot( item );
				if (his && item.defaultAction() != null && !(item instanceof Rucksack)) all.add( new GearSheet.Flat( word( kept == -1 ? "quick" : "unquick" ), false, () -> {
					int to = 0;
					for (int i = WndBag.QUICK - 1; i >= 0; i--) if (Dungeon.quickslot.getItem( i ) == null) to = i;
					main.closeCard();
					if (kept == -1) Dungeon.quickslot.setSlot( to, item );
					else Dungeon.quickslot.clearSlot( kept );
					Item.updateQuickslot();
					WndBag.refreshSoon();
				} ) );
			}
			if (dealt && item instanceof TestGun) all.add( new GearSheet.Flat( word( "about" ), false, () -> { main.closeCard(); main.look( item ); } ) );
			if (his && !dealt) all.add( new GearSheet.Flat( word( "drop" ), false, () -> main.dropTapped( item, pane ) ) );

			RimPatch bg = RimPatch.itemWindow();
			add( bg );
			RenderedTextBlock name = PixelScene.renderTextBlock( Messages.titleCase( item.name() ), 7 );
			name.maxWidth( W );
			name.hardlight( RimPatch.BRIGHT );
			add( name );
			String kind = item.kindName(), kg = LoadGauge.kg( com.shatteredpixel.shatteredpixeldungeon.items.Weight.of( item ) ) + "kg";
			RenderedTextBlock line = PixelScene.renderTextBlock( (kind == null || kind.isEmpty() ? "" : kind + " · ") + kg, 6 );
			line.maxWidth( W );
			line.hardlight( RimPatch.LABEL );
			add( line );
			int rows = (all.size() + 1) / 2;
			float most = PixelScene.uiCamera.height - 2 * (2 + MARGIN), top = name.height() + line.height() + 9;
			Told told = new Told();
			float end = item instanceof TestGun ? top : tell( told, item, top );
			if (end > top && end + 4 + (rows * (BUTTON + 1) - 1) > most){
				told.destroy();
				all.add( new GearSheet.Flat( word( "about" ), false, () -> { main.closeCard(); main.look( item ); } ) );
				rows = (all.size() + 1) / 2;
			} else if (end > top){
				add( told );
				top = end + 4;
			} else told = null;
			float h = top + rows * (BUTTON + 1) - 1;

			//beside the thing, to its right if there is room
			Camera c = slot.camera(), u = PixelScene.uiCamera;
			Point p = c.cameraToScreen( slot.left(), slot.top() ), q = c.cameraToScreen( slot.right(), slot.top() );
			float l = p.x / u.zoom, r = q.x / u.zoom, x = r + 4 + MARGIN;
			if (x + W + MARGIN > u.width - 2) x = l - 4 - MARGIN - W;
			if (x < 2 + MARGIN) x = 2 + MARGIN;
			float y = Math.max( 2 + MARGIN, Math.min( u.height - 2 - MARGIN - h, p.y / u.zoom ) );
			//(upright there is none at its sides: over it, or else under it)
			if (main.upright()){
				float top0 = p.y / u.zoom, low = c.cameraToScreen( slot.left(), slot.bottom() ).y / u.zoom;
				x = Math.max( 2 + MARGIN, Math.min( u.width - 2 - MARGIN - W, (l + r - W) / 2 ) );
				y = top0 - 4 - MARGIN - h;
				if (y < 2 + MARGIN) y = low + 4 + MARGIN;
				if (y + h + MARGIN > u.height - 2) y = Math.max( 2 + MARGIN, u.height - 2 - MARGIN - h );
			}
			x = Math.round( x );
			y = Math.round( y );

			bg.x = x - bg.marginLeft();
			bg.y = y - bg.marginTop();
			bg.size( W + bg.marginHor(), h + bg.marginVer() );
			name.setPos( x, y );
			line.setPos( x, y + name.height() + 4 );
			if (told != null && told.parent == this) told.to( x, y );
			PixelScene.align( name );
			PixelScene.align( line );
			ground.x = bg.x;
			ground.y = bg.y;
			ground.width = bg.width;
			ground.height = bg.height;
			for (int i = 0; i < all.size(); i++){
				boolean alone = i == all.size() - 1 && i % 2 == 0;
				all.get( i ).setRect( x + i % 2 * (W / 2f + 0.5f), y + top + i / 2 * (BUTTON + 1), alone ? W : W / 2f - 0.5f, BUTTON );
				add( all.get( i ) );
			}
		}

		//the words and numbers of its window (WndInfoItem), from here down; where they end
		private static float tell( Group g, Item item, float y ){
			float at = y;
			String info = item.info();
			if (info != null && !info.isEmpty()){
				RenderedTextBlock t = PixelScene.renderTextBlock( info, 7 );
				t.maxWidth( W );
				t.hardlight( RimPatch.TEXT );
				t.setPos( 0, at + 2 );
				g.add( t );
				at = t.bottom() + 4;
			}
			for (String[] s : item.stats()){
				RenderedTextBlock n = PixelScene.renderTextBlock( s[0], 7 ), v = PixelScene.renderTextBlock( s[1], 7 );
				n.hardlight( RimPatch.LABEL );
				v.hardlight( RimPatch.TEXT );
				v.maxWidth( (int)(W - n.width() - 6) );
				n.setPos( 0, at + 1 );
				v.setPos( W - v.width(), at + 1 );
				g.add( n );
				g.add( v );
				at += Math.max( LINE + 1, v.height() + 3 );
			}
			if (at > y) RimPatch.block( g, 0, y - 2, W, 1, RimPatch.EDGE_DIM );
			return at;
		}
	}
}
