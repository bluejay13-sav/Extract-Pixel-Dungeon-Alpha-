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

package com.watabou.noosa.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.watabou.noosa.Game;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;

public enum Sample {

	INSTANCE;

	protected HashMap<Object, Sound> ids = new HashMap<>();

	private boolean enabled = true;

	//Extract Pixel Dungeon: what is not to be heard just now (actors.buffs.Hush)
	public interface Mute { boolean mutes( Object id ); }
	public static Mute mute = null;
	//and how much of everything still gets through: 1 is all, less is quieter and duller (scenes.BacklaneStory)
	public static float muffle = 1f;
	private float globalVolume = 1f;

	public synchronized void reset() {

		for (Sound sound : ids.values()){
			sound.dispose();
		}
		
		ids.clear();
		delayedSFX.clear();

	}

	public synchronized void pause() {
		for (Sound sound : ids.values()) {
			sound.pause();
		}
	}

	public synchronized void resume() {
		for (Sound sound : ids.values()) {
			sound.resume();
		}
	}

	private static HashMap<String, Float> small = null; //0: a file of its own
	private static boolean speaker = false;
	private static float look = 0;
	private static final float LOOK = 1.5f;

	//is it a phone's own speaker that gives the sound
	public static boolean speaker(){
		if (small == null){
			small = new HashMap<>();
			try {
				com.badlogic.gdx.files.FileHandle list = Gdx.files.internal( "sounds_phone/list.txt" );
				if (list.exists()) for (String line : list.readString( "UTF-8" ).split( "\r?\n" )){
					int at = line.indexOf( ' ' );
					if (at > 0) small.put( "sounds/" + line.substring( 0, at ), line.endsWith( "*" ) ? 0f : Float.parseFloat( line.substring( at + 1 ) ) );
				}
			} catch (Exception e){
				Game.reportException(e);
			}
			speaker = !small.isEmpty() && !Game.platform.earphones();
		}
		return speaker;
	}

	public static String fileOf( String asset ){
		if (!speaker()) return asset;
		Float loud = small.get( asset );
		return loud != null && loud == 0 ? "sounds_phone/" + asset.substring( asset.indexOf( '/' ) + 1 ) : asset;
	}

	public static float loudOf( Object asset ){
		if (!speaker()) return 1f;
		Float loud = small.get( asset );
		return loud == null || loud == 0 ? 1f : loud;
	}

	//earphones put in or taken out
	private void listen(){
		if ((look -= Game.elapsed) > 0) return;
		look = LOOK;
		speaker();
		if (small.isEmpty() || speaker != Game.platform.earphones()) return;
		speaker = !speaker;
		synchronized (this){
			for (Object id : ids.keySet()){
				Float loud = small.get( id );
				if (loud != null && loud == 0) synchronized (loadingQueue){
					if (!loadingQueue.contains( id )) loadingQueue.add( (String) id );
				}
			}
		}
	}

	public synchronized void load( final String asset){
		if (asset != null) {
			try {
				Sound newSound = Gdx.audio.newSound(Gdx.files.internal(fileOf(asset)));
				Sound old = ids.put(asset, newSound);
				if (old != null) old.dispose();
			} catch (Exception e){
				Game.reportException(e);
			}
		}
	}

	private static final LinkedList<String> loadingQueue = new LinkedList<>();

	//queues multiple assets for loading, which happens in update()
	// this prevents blocking while we load many assets
	public void load( final String[] assets ) {
		synchronized (loadingQueue) {
			for (String asset : assets) {
				if (!ids.containsKey(asset) && !loadingQueue.contains(asset)) {
					loadingQueue.add(asset);
				}
			}
		}
	}

	public synchronized void unload( Object src ) {
		if (ids.containsKey( src )) {
			ids.get( src ).dispose();
			ids.remove( src );
		}
	}

	//Extract Pixel Dungeon: is it there to be played
	public synchronized boolean has( Object id ){ return ids.containsKey( id ); }

	public long play( Object id ) {
		return play( id, 1 );
	}

	public long play( Object id, float volume ) {
		return play( id, volume, volume, 1 );
	}
	
	public long play( Object id, float volume, float pitch ) {
		return play( id, volume, volume, pitch );
	}
	
	public synchronized long play( Object id, float leftVolume, float rightVolume, float pitch ) {
		float volume = Math.max(leftVolume, rightVolume);
		float pan = rightVolume - leftVolume;
		if (mute != null && mute.mutes( id )) return -1;
		if (enabled && ids.containsKey( id )) {
			return ids.get(id).play( globalVolume*volume*muffle*loudOf( id ), pitch*(0.75f + 0.25f*muffle), pan );
		} else {
			return -1;
		}
	}

	private class DelayedSoundEffect{
		Object id;
		float delay;

		float leftVol;
		float rightVol;
		float pitch;
	}

	private static final HashSet<DelayedSoundEffect> delayedSFX = new HashSet<>();

	public void playDelayed( Object id, float delay ){
		playDelayed( id, delay, 1 );
	}

	public void playDelayed( Object id, float delay, float volume ) {
		playDelayed( id, delay, volume, volume, 1 );
	}

	public void playDelayed( Object id, float delay, float volume, float pitch ) {
		playDelayed( id, delay, volume, volume, pitch );
	}

	public void playDelayed( Object id, float delay, float leftVolume, float rightVolume, float pitch ) {
		if (delay <= 0) {
			play(id, leftVolume, rightVolume, pitch);
			return;
		}
		DelayedSoundEffect sfx = new DelayedSoundEffect();
		sfx.id = id;
		sfx.delay = delay;
		sfx.leftVol = leftVolume;
		sfx.rightVol = rightVolume;
		sfx.pitch = pitch;
		synchronized (delayedSFX) {
			delayedSFX.add(sfx);
		}
	}

	public void update(){
		listen();
		synchronized (loadingQueue) {
			//Extract Pixel Dungeon: as many as fit in 5 ms of a picture, not one: with over 300 sounds the last ones (footsteps) were missing for the first seconds
			long began = System.nanoTime();
			while (!loadingQueue.isEmpty() && System.nanoTime() - began < 5000000L) {
				load(loadingQueue.poll());
			}
		}

		synchronized (delayedSFX) {
			if (delayedSFX.isEmpty()) return;
			for (DelayedSoundEffect sfx : delayedSFX.toArray(new DelayedSoundEffect[0])) {
				sfx.delay -= Game.elapsed;
				if (sfx.delay <= 0) {
					delayedSFX.remove(sfx);
					play(sfx.id, sfx.leftVol, sfx.rightVol, sfx.pitch);
				}
			}
		}
	}

	public void enable( boolean value ) {
		enabled = value;
	}

	public void volume( float value ) {
		globalVolume = value;
	}

	public boolean isEnabled() {
		return enabled;
	}
	
}