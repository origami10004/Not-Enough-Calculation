package com.origami10004.necalc.data.ingredient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;

import com.origami10004.necalc.gui.GuiCommon;

import java.util.List;
import java.util.ArrayList;

public abstract class Ingredients {
	public static final Ingredients EMPTY = new Ingredients(0.0) {
		@Override
		protected String buildDisplayName() {
			return "";
		}

		@Override
		protected List<String> buildTooltip(Minecraft mc) {
			return new ArrayList<>();
		}

		@Override
		public void render(GuiCommon parent, int x, int y) {
			// Do nothing
		}

		@Override
		public void renderValue(GuiCommon parent, int x, int y, double customValue) {
			// Do nothing
		}

		@Override
		public String formatValue(double value) {
			return "";
		}

		@Override
		public String serialize() {
			return "";
		}

		@Override
		public boolean equals(Object obj) {
			return obj instanceof Ingredients && ((Ingredients) obj).isEmpty();
		}

		@Override
		public int hashCode() {
			return 0;
		}

		@Override
		public boolean isEmpty() {
			return true;
		}

		@Override
		public Ingredients copy() {
			return this;
		}

		@Override
		public void setValue(double value) {
			// Do nothing
		}

		@Override
		public ItemStack getStack() {
			return ItemStack.EMPTY;
		}
	};


	private double value;
	private static long textCacheVersion;
	private long cachedTextVersion = -1;
	private String cachedDisplayName;
	private List<String> cachedTooltip;
	private boolean cachedAdvancedTooltips;

	// Called after resource reloads, including language and resource pack changes.
	public static void invalidateTextCaches() {
		textCacheVersion++;
	}

	private void checkTextCacheVersion() {
		if (cachedTextVersion != textCacheVersion) {
			cachedDisplayName = null;
			cachedTooltip = null;
			cachedTextVersion = textCacheVersion;
		}
	}

	public final String getDisplayName() {
		checkTextCacheVersion();
		if (cachedDisplayName == null) {
			cachedDisplayName = buildDisplayName();
		}
		return cachedDisplayName;
	}

	public final List<String> getTooltip(Minecraft mc) {
		checkTextCacheVersion();
		boolean advanced = mc.gameSettings.advancedItemTooltips;
		if (cachedTooltip == null || cachedAdvancedTooltips != advanced) {
			cachedTooltip = new ArrayList<>(buildTooltip(mc));
			cachedAdvancedTooltips = advanced;
		}
		// Callers may append contextual information without modifying the cache.
		return new ArrayList<>(cachedTooltip);
	}

	public final String getSearchableText() {
		StringBuilder sb = new StringBuilder();
		sb.append(getDisplayName());
		for (String line : getTooltip(Minecraft.getMinecraft())) {
			sb.append(' ').append(line);
		}
		return sb.toString().toLowerCase();
	}

	protected Ingredients(double value) {
		this.value = value;
	}

	public double getValue() {
		return value;
	}

	public void setValue(double value) {
		this.value = Math.max(0, value);
	}

	public boolean isEmpty() {
		return false;
	}

	public String formatValue() {
		return formatValue(getValue());
	}

	public void renderValue(GuiCommon parent, int x, int y) {
		renderValue(parent, x, y, getValue());
	}

	public void renderValue(GuiCommon parent, int x, int y, double customValue) {
		render(parent, x, y);

		String text = formatValue(customValue);
		if (text.isEmpty()) return;
		GlStateManager.disableDepth();
		GlStateManager.disableBlend();
		GlStateManager.pushMatrix();

		float scale;
		if (text.length() > 3) {
			scale = 0.5f;
		} else {
			scale = 0.75f;
		}
		GlStateManager.scale(scale, scale, 1.0f);

		int width = parent.getFontRenderer().getStringWidth(text);

		float textX = ((x + 16) / scale) - width;
		float textY = ((y + 16) / scale) - 8;

		parent.getFontRenderer().drawStringWithShadow(text, textX, textY, 0xFFFFFF);

		GlStateManager.popMatrix();
		GlStateManager.enableBlend();
		GlStateManager.enableDepth();
	}
	
	public int getColour() {
		return 0xFFFFFF;
	}

	public abstract void render(GuiCommon parent, int x, int y);
	protected abstract String buildDisplayName();
	protected abstract List<String> buildTooltip(Minecraft mc);
	public abstract String formatValue(double value);
	public abstract String serialize();
	public abstract Ingredients copy();
	public abstract Object getStack();

	// Forced overrides
	@Override
	public abstract boolean equals(Object obj);
	@Override
	public abstract int hashCode();
}
