package com.origami10004.necalc.gui;

import org.lwjgl.input.Keyboard;

import com.origami10004.necalc.Necalc;
import com.origami10004.necalc.data.CalculatorState;
import com.origami10004.necalc.data.ingredient.Ingredients;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;

public class RateEditHelper {
	private static final int PANEL_W  = 100;
	private static final int PANEL_H  = 28;
	private static final ResourceLocation BG_TEXTURE = new ResourceLocation("necalc", "textures/gui/rate_editor.png");

	private GuiProductionCalc parent;
	private int activeSlot = -1;
	private boolean isOpen = false;
	private double currentRate = 0.0;
	private int panelX = 0;
	private int panelY = 0;
	private GuiTextField rateInputField;

	public RateEditHelper(GuiProductionCalc parent) {
		this.parent = parent;
	}

	public void openSlot(int slotIndex, int slotX, int slotY) {
		this.activeSlot = slotIndex;
		isOpen = true;
		this.panelX = slotX - 5;
		this.panelY = slotY - 5;
		this.currentRate = CalculatorState.getTargetSlotRate(slotIndex);
		Minecraft mc = parent.mc;
		this.rateInputField = new GuiTextField(0, mc.fontRenderer, this.panelX + 25, this.panelY + 4, PANEL_W - 29, PANEL_H - 8);
		this.rateInputField.setText(Double.toString(this.currentRate));
		this.rateInputField.setCursorPositionEnd();
		this.rateInputField.setFocused(true);
		
	}
	public void close() {
		this.activeSlot = -1;
		isOpen = false;
	}
	public boolean isOpen() {
		return isOpen;
	}
	public int getActiveSlot() {
		return activeSlot;
	}
	public double getNewRate() {
		return currentRate;
	}
	public boolean hovered(int mouseX, int mouseY) {
		return isOpen && mouseX >= panelX && mouseX < panelX + PANEL_W && mouseY >= panelY && mouseY < panelY + PANEL_H;
	}

	public void reInit(int gx, int targetY) {
		if (!isOpen) return;
		int slotX = gx + GuiProductionCalc.INDENT_L + 4 + (this.activeSlot % GuiProductionCalc.SLOTS_PER_ROW) * GuiProductionCalc.SLOT_SIZE;
		int slotY = targetY + (this.activeSlot / GuiProductionCalc.SLOTS_PER_ROW - parent.targetScrollRow) * GuiProductionCalc.SLOT_SIZE;
		this.panelX = slotX - 5;
		this.panelY = slotY - 5;
		this.rateInputField.x = this.panelX + 25;
		this.rateInputField.y = this.panelY + 4;
	}

	public void drawOverlay(int mouseX, int mouseY) {
		if (!isOpen) return;
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.pushMatrix();
		GlStateManager.translate(0, 0, 300); // Ensure the overlay is drawn above other GUI elements
		this.parent.mc.getTextureManager().bindTexture(BG_TEXTURE);
		this.parent.drawModalRectWithCustomSizedTexture(panelX, panelY, 0, 0, PANEL_W, PANEL_H, PANEL_W, PANEL_H);
		this.rateInputField.drawTextBox();
		GlStateManager.popMatrix();
	}

	public boolean mouseClicked(int mouseX, int mouseY, int mouseButton) {
		if (!isOpen) return false;
		if (mouseX >= panelX && mouseX < panelX + PANEL_W && mouseY >= panelY && mouseY < panelY + PANEL_H) {
			if (mouseButton == 1) {
				this.rateInputField.setText("");
				this.rateInputField.setFocused(true);
			} else {
				this.rateInputField.mouseClicked(mouseX, mouseY, mouseButton);
			}
			return true;
		}
		return this.rateInputField.mouseClicked(mouseX, mouseY, mouseButton);
	}

	public boolean keyTyped(char typedChar, int keyCode) {
		if (!isOpen) return false;
		if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
			String text = rateInputField.getText();
			if (text.startsWith(".")) text = "0" + text;
			if (text.endsWith(".")) text += "0";
			double rate;
			try {
				rate = text.isEmpty() ? 0.0 : Double.parseDouble(text);
			} catch (NumberFormatException exception) {
				Necalc.logger.warn("Invalid rate input: " + text, exception);
				return true;
			}
			if (rate <= 0.0) {
				CalculatorState.setTargetSlot(activeSlot, Ingredients.EMPTY);
			} else {
				CalculatorState.setTargetSlotRate(activeSlot, rate);
			}
			close();
			return true;
		}

		if (keyCode == Keyboard.KEY_ESCAPE) {
			close();
			return true;
		}

		boolean ctrlA = keyCode == Keyboard.KEY_A && (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL));
		boolean ctrlC = keyCode == Keyboard.KEY_C && (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL));
		boolean ctrlV = keyCode == Keyboard.KEY_V && (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL));
		boolean ctrlX = keyCode == Keyboard.KEY_X && (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL));

		if (Character.isDigit(typedChar) || keyCode == Keyboard.KEY_BACK || keyCode == Keyboard.KEY_DELETE || keyCode == Keyboard.KEY_LEFT || keyCode == Keyboard.KEY_RIGHT) {
			this.rateInputField.textboxKeyTyped(typedChar, keyCode);
		} else if (typedChar == '.' && (!this.rateInputField.getText().contains(".")
				|| this.rateInputField.getSelectedText().contains("."))) {
			this.rateInputField.textboxKeyTyped(typedChar, keyCode);
		} else if (ctrlA) {
			this.rateInputField.setCursorPositionZero();
			this.rateInputField.setSelectionPos(this.rateInputField.getText().length());
		} else if (ctrlC) {
			String selectedText = this.rateInputField.getSelectedText();
			if (!selectedText.isEmpty()) {
				GuiScreen.setClipboardString(selectedText);
			}
		} else if (ctrlV) {
			String clipboardText = GuiScreen.getClipboardString();
			if (clipboardText != null && !clipboardText.isEmpty()) {
				String sanitised = clipboardText.replaceAll("[^0-9.]", "");
				if (this.rateInputField.getText().contains(".")
						&& !this.rateInputField.getSelectedText().contains(".")) {
					sanitised = sanitised.replaceAll("\\.", "");
				} else if (sanitised.indexOf(".") != sanitised.lastIndexOf(".")) {
					int first = sanitised.indexOf(".");
					sanitised = sanitised.substring(0, first + 1) + sanitised.substring(first + 1).replaceAll("\\.", "");
				}
				this.rateInputField.writeText(sanitised);
			}
		} else if (ctrlX) {
			String selectedText = this.rateInputField.getSelectedText();
			if (!selectedText.isEmpty()) {
				GuiScreen.setClipboardString(selectedText);
				this.rateInputField.writeText("");
			}
		}
		return true;
	}

	public void updateCursorCounter() {
		if (isOpen) this.rateInputField.updateCursorCounter();
	}
}
