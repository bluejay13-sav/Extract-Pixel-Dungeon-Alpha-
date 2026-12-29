package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.RimPatch;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;

public class TimePasses extends InputHold {

	private static final float DARKER = .5f, STAYS = 1.3f, LIGHTER = .5f;

	private final ColorBlock dark;
	private final RenderedTextBlock says;
	private float gone = 0;

	private TimePasses( String text ){
		super();
		dark = new ColorBlock( PixelScene.uiCamera.width, PixelScene.uiCamera.height, 0xFF000000 );
		dark.camera = PixelScene.uiCamera;
		dark.alpha( 0 );
		says = PixelScene.renderTextBlock( text, 9 );
		says.camera = PixelScene.uiCamera;
		says.hardlight( RimPatch.BRIGHT );
		says.setPos( PixelScene.align( (PixelScene.uiCamera.width - says.width()) / 2 ), PixelScene.align( (PixelScene.uiCamera.height - says.height()) / 2 ) );
		says.alpha( 0 );
	}

	public static void play( String text ){
		if (!(Game.scene() instanceof GameScene)) return;
		TimePasses t = new TimePasses( text );
		Game.scene().add( t.dark );
		Game.scene().add( t.says );
		Game.scene().add( t );
	}

	@Override
	protected boolean over(){ return gone > DARKER + STAYS + LIGHTER; }

	@Override
	public void update() {
		gone += Game.elapsed;
		float a = Math.max( 0, Math.min( 1, Math.min( gone / DARKER, (DARKER + STAYS + LIGHTER - gone) / LIGHTER ) ) );
		dark.alpha( a );
		says.alpha( a );
		super.update();
	}

	@Override
	public void destroy() {
		super.destroy();
		dark.killAndErase();
		says.killAndErase();
	}
}
