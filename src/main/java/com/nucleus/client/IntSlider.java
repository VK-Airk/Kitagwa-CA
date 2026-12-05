package com.nucleus.client;

import static com.mojang.blaze3d.platform.InputConstants.KEY_BACKSPACE;
import static com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE;
import static com.mojang.blaze3d.platform.InputConstants.KEY_NUMPADENTER;
import static com.mojang.blaze3d.platform.InputConstants.KEY_RETURN;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;

import java.util.function.IntConsumer;
import dev.purplepad.KcaTheme;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

/**
 * Integer slider laid out like a settings row: the name on the left, the
 * value in a chip on the right, and a thin track with a round-ish knob
 * underneath, so the text never sits on top of the bar and it is obvious
 * what to grab.
 *
 * <p>Percent sliders that go past 100% mark 100% on the track and snap to
 * it when dragged close, so "back to normal" is one easy flick. Arrow
 * keys nudge by one when the slider is focused (vanilla behavior).
 * Dragging updates live; the screen saves config on close.
 */
public class IntSlider extends AbstractSliderButton {
	/** Snap radius around the marked default, as a fraction of the range. */
	private static final double SNAP = 0.025;

	private final String label;
	private final IntConsumer onChange;
	private final int min;
	private final int max;
	private final String suffix;
	/** Marked "normal" value (Integer.MIN_VALUE = none). */
	private final int mark;
	/** Accent color (RGB); the config screen sets it to the tab's color. */
	public int accent = 0x5AA9FF;

    void previewPose(int pitch,int yaw){
        if(label.equals("Pitch (X)"))value=fracOf(pitch);
        else if(label.equals("Yaw (Y)"))value=fracOf(yaw);
        else return;
        updateMessage();
    }
    boolean typing(){return entry!=null;}
    private String entry;
    private boolean replaceEntry;
    private void commit() {
        if(entry!=null) {
            try {
                int number=clamp(Integer.parseInt(entry),min,max);
                value=fracOf(number);onChange.accept(number);updateMessage();
            } catch(NumberFormatException ignored) {}
            entry=null;
        }
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean twice){
        if(active && visible && event.button()==MOUSE_BUTTON_LEFT && isMouseOver(event.x(),event.y()) && event.y()<getY()+11 && event.x()>getX()+getWidth()-48){
            entry=Integer.toString(current());replaceEntry=true;return true;
        }
        commit();
        return super.mouseClicked(event,twice);
    }
    @Override public void setFocused(boolean focus){if(!focus)commit();super.setFocused(focus);}
    @Override public boolean charTyped(net.minecraft.client.input.CharacterEvent event){
        if(entry==null)return super.charTyped(event);
        String next=(replaceEntry?"":entry)+event.codepointAsString();
        if(next.matches("-?[0-9]{0,8}")){entry=next;replaceEntry=false;}
        return true;
    }
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent key){
        if(entry==null)return super.keyPressed(key);
        switch(key.key()){
            case KEY_RETURN,KEY_NUMPADENTER -> commit();
            case KEY_ESCAPE -> entry=null;
            case KEY_BACKSPACE -> {entry=replaceEntry || entry.isEmpty()?"":entry.substring(0,entry.length()-1);replaceEntry=false;}
            default -> {return false;}
        }
        return true;
    }
    @Override protected void onDrag(net.minecraft.client.input.MouseButtonEvent e,double dx,double dy){if(entry==null)super.onDrag(e,dx,dy);}


	public IntSlider(int x, int y, int width, String label, int min, int max, int initial, IntConsumer onChange) {
		this(x, y, width, label, min, max, initial, "", onChange);
	}

	public IntSlider(int x, int y, int width, String label, int min, int max, int initial, String suffix,
		IntConsumer onChange) {
		super(x, y, width, DEFAULT_HEIGHT, Component.literal(label),
			(clamp(initial, min, Math.max(min + 1, max)) - min) / (double) Math.max(1, max - min));
		this.label = label;
		this.onChange = onChange;
		this.min = min;
		this.max = Math.max(min + 1, max);
		this.suffix = suffix == null ? "" : suffix;
		this.mark = "%".equals(this.suffix) && min < 100 && this.max > 100 ? 100 : Integer.MIN_VALUE;
		updateMessage();
	}

	private static int clamp(int v, int min, int max) {
		return Math.min(max, Math.max(min, v));
	}

	private int current() {
		return min + (int) Math.round(this.value * (max - min));
	}

	private double fracOf(int v) {
		return (v - min) / (double) (max - min);
	}

	@Override
	protected void updateMessage() {
		// Narration / tooltips read this; the row draws label and value itself.
		setMessage(Component.literal(label + ": " + current() + suffix));
	}

	@Override
	protected void applyValue() {
		if (mark != Integer.MIN_VALUE && Math.abs(this.value - fracOf(mark)) < SNAP && current() != mark) {
			this.value = fracOf(mark);
			updateMessage();
		}
		this.onChange.accept(current());
	}

    @Override public void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        int x=getX(),y=getY(),w=getWidth(),accentColor=0xff000000|accent;
        int color=active?0xffefdfeb:0xff9d8a99;
        String val=entry==null?current()+suffix:entry+"|";
        int chip=Math.max(31,(int)Math.ceil(dev.purplepad.MenuType.width(val,8.5f))+9);
        dev.purplepad.MenuType.draw(g,dev.purplepad.MenuType.fit(label,w-chip-4,9f),x,y,9f,color);
        KcaTheme.rounded(g,x+w-chip,y-2,chip,13,3,0xff5b4859);
        KcaTheme.rounded(g,x+w-chip+1,y-1,chip-2,11,2,0xff241c29);
        dev.purplepad.MenuType.center(g,val,x+w-chip/2,y,8.5f,accentColor);
        int left=x+4,right=x+w-4,track=y+16,pos=left+(int)Math.round(value*(right-left));
        g.fill(left,track,right,track+2,0xff594a5b);
        g.fill(left,track,pos,track+2,accentColor);
        if(mark!=Integer.MIN_VALUE){
            int tick=left+(int)Math.round(fracOf(mark)*(right-left));
            g.fill(tick,track-1,tick+1,track+3,0xffc6a4b7);
        }
        dev.purplepad.DiamondControl.marker(g,pos,track+1,4,isHoveredOrFocused()?0xffffe1ef:accentColor,active?1:.4f,true);
    }
}
