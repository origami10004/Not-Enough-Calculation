package com.origami10004.necalc.gui;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;

import java.awt.Rectangle;
import java.io.IOException;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.origami10004.necalc.data.RecipeState;
import com.origami10004.necalc.data.ingredient.*;

// This class is used for both the recipe editor and the new recipe GUI as they share very similar layout
public class GuiRecipeEditor extends GuiCommon {
	// GUI textures
	private static final ResourceLocation BG_TEXTURE = new ResourceLocation("necalc", "textures/gui/edit_recipe.png");
	private static final ResourceLocation BUTTON_TEXTURE = new ResourceLocation("necalc", "textures/gui/recipe_buttons.png");

	// constants for gui layout
	private static final int GUI_WIDTH = 184;
	private static final int GUI_HEIGHT = 266;
	public static final int IO_ROWS = 2;
	public static final int SLOTS_PER_ROW = 8;
	private static final int SLOT_SIZE = 18;
	private static final int FIELD_WIDTH = 50;
	private static final int FIELD_HEIGHT = 18;
	private static final int BUTTON_SIZE = 20;


	@Override
	public int getActiveTab() {
		return 4;
	}

	// instance variables
	private final GuiCommon parent;
	private final boolean isNewRecipe;
	private int inputGrid;
	private int outputGrid;
	private int machineY;
	private int buttonY;
	private GuiTextField timeInputField;

	protected int inputScrollRow = 0;
	private float inputScrollPercent = 0.0f;
	private boolean draggingInputScroll = false;
	protected int outputScrollRow = 0;
	private float outputScrollPercent = 0.0f;
	private boolean draggingOutputScroll = false;
	private CountEditHelper editOverlay = new CountEditHelper(this);

	private int gx, gy;

	public GuiRecipeEditor(InventoryPlayer playerInv, GuiCommon parent, boolean isNewRecipe) {
		super(new NecalcContainer(playerInv, true, 9, 213));
		this.parent = parent;
		this.playerInv = playerInv;
		this.isNewRecipe = isNewRecipe;
	}
	
	@Override
	public void initGui() {
		this.xSize = GUI_WIDTH;
		this.ySize = GUI_HEIGHT + TAB_H;
		super.initGui();
		this.gx = guiLeft;
		this.gy = guiTop;
		if (this.timeInputField == null) {
			this.timeInputField = new GuiTextField(0, this.fontRenderer, this.gx + GUI_WIDTH / 2, this.gy + 106, FIELD_WIDTH, FIELD_HEIGHT);
			this.timeInputField.setText(String.valueOf(RecipeState.getTime()));
			this.timeInputField.setCursorPositionEnd();
			this.timeInputField.setFocused(false);
		} else {
			this.timeInputField.x = this.gx + GUI_WIDTH / 2;
			this.timeInputField.y = this.gy + 106;
		}
		this.editOverlay.reInit(this.gx, this.gy + TAB_H + 29);
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
		this.drawDefaultBackground();
		this.mc.getTextureManager().bindTexture(BG_TEXTURE);
		drawModalRectWithCustomSizedTexture(this.gx, this.gy + TAB_H, 0, 0, GUI_WIDTH, GUI_HEIGHT, GUI_WIDTH, GUI_HEIGHT);
		drawTabStrip(gx, gy);

		int curY = gy + TAB_H;

		if (isNewRecipe) {
			this.fontRenderer.drawString(I18n.format("necalc.gui.recipe.add"), this.gx + 8, curY + 6, 0xFF000000);
		} else {
			this.fontRenderer.drawString(I18n.format("necalc.gui.recipe.edit"), this.gx + 8, curY + 6, 0xFF000000);
		}
		curY += 13;

		// inputs
		this.fontRenderer.drawString(I18n.format("necalc.gui.recipe.input"), this.gx + 12, curY + 6, 0xFF000000);
		this.inputGrid = curY + 16;
		for (int row = 0; row < IO_ROWS; row++) {
			int actual = row + this.inputScrollRow;
			for (int col = 0; col < SLOTS_PER_ROW; col++) {
				int slotX = this.gx + 12 + col * SLOT_SIZE;
				int slotY = this.inputGrid + row * SLOT_SIZE;
				this.drawItemSlot(slotX, slotY);

				Ingredients curIng = RecipeState.getInput(actual * SLOTS_PER_ROW + col);
				curIng.renderValue(this, slotX + 1, slotY + 1);
			}
		}
		drawInputScrollBar();
		curY += IO_ROWS * SLOT_SIZE + 18;

		// machine
		this.fontRenderer.drawString(I18n.format("necalc.gui.recipe.machine"), this.gx + 12, curY, 0xFF000000);
		int machineX = this.gx + 12;
		this.machineY = curY + 10;
		this.drawItemSlot(machineX, machineY);
		RecipeState.getMachine().render(this, machineX + 1, machineY + 1);

		// time entry
		this.fontRenderer.drawString(I18n.format("necalc.gui.recipe.time"), this.gx + GUI_WIDTH / 2, curY, 0xFF000000);
		this.timeInputField.drawTextBox();


		curY += SLOT_SIZE + 12;

		// Outputs
		this.fontRenderer.drawString(I18n.format("necalc.gui.recipe.output"), this.gx + 12, curY, 0xFF000000);
		this.outputGrid = curY + 10;
		for (int row = 0; row < IO_ROWS; row++) {
			int actual = row + this.outputScrollRow;
			for (int col = 0; col < SLOTS_PER_ROW; col++) {
				int slotX = this.gx + 12 + col * SLOT_SIZE;
				int slotY = this.outputGrid + row * SLOT_SIZE;
				this.drawItemSlot(slotX, slotY);

				Ingredients curIng = RecipeState.getOutput(actual * SLOTS_PER_ROW + col);
				curIng.renderValue(this, slotX + 1, slotY + 1);
			}
		}
		drawOutputScrollBar();
		curY += IO_ROWS * SLOT_SIZE + 14;

		// Buttons
		this.buttonY = curY;
		drawButton(this.gx + 12, curY, BUTTON_SIZE, BUTTON_SIZE, "", mouseX, mouseY, false, true);
		drawButton(this.gx + 32, curY, BUTTON_SIZE, BUTTON_SIZE, "", mouseX, mouseY, false, true);
		this.mc.getTextureManager().bindTexture(BUTTON_TEXTURE);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		drawModalRectWithCustomSizedTexture(this.gx + 14, curY + 2, 0, 0, 16, 16, 48, 16);
		drawModalRectWithCustomSizedTexture(this.gx + 34, curY + 2, 16, 0, 16, 16, 48, 16);
		if (!isNewRecipe) {
			drawButton(this.gx + 52, curY, BUTTON_SIZE, BUTTON_SIZE, "", mouseX, mouseY, false, true);
			this.mc.getTextureManager().bindTexture(BUTTON_TEXTURE);
			GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
			drawModalRectWithCustomSizedTexture(this.gx + 54, curY + 2, 32, 0, 16, 16, 48, 16);
		}
		curY += 26;
		
		this.fontRenderer.drawString(I18n.format("necalc.gui.inventory"), this.gx + 8, curY, 0xFF000000);
		drawPlayerInventory(this.gx + 8, curY + 11, mouseX, mouseY, this.playerInv);

		this.editOverlay.drawOverlay(mouseX, mouseY);
	}

	@Override
	public void renderHoveredToolTip(int mouseX, int mouseY) {
		if (this.editOverlay.hovered(mouseX, mouseY))  return;

		drawTabTooltips(mouseX, mouseY, this.gx, this.gy);

		// Help
		if (mouseX >= this.gx + 160 && mouseX < this.gx + 170 && mouseY >= this.gy + TAB_H + 18 && mouseY < this.gy + TAB_H + 28) {
			this.drawHoveringText(
					fontRenderer.listFormattedStringToWidth(I18n.format("necalc.gui.recipe_help"), 100),
					mouseX, mouseY);
		}

		// Inputs
		int hoverSlot = getInputSlotAt(mouseX, mouseY);
		if (hoverSlot != -1) {
			Ingredients ing = RecipeState.getInput(hoverSlot);
			this.drawHoveringText(ing.getTooltip(this.mc), mouseX, mouseY);
		}

		// Machine
		if (mouseX >= this.gx + 12 && mouseX < this.gx + 12 + SLOT_SIZE
					&& mouseY >= this.machineY && mouseY < this.machineY + SLOT_SIZE) {
			Ingredients ing = RecipeState.getMachine();
			this.drawHoveringText(ing.getTooltip(this.mc), mouseX, mouseY);
		}

		// Outputs
		hoverSlot = getOutputSlotAt(mouseX, mouseY);
		if (hoverSlot != -1) {
			Ingredients ing = RecipeState.getOutput(hoverSlot);
			this.drawHoveringText(ing.getTooltip(this.mc), mouseX, mouseY);
			return;
		}

		// Buttons
		if (mouseX >= this.gx + 12 && mouseX < this.gx + 12 + BUTTON_SIZE
					&& mouseY >= this.buttonY && mouseY < this.buttonY + BUTTON_SIZE) {
			this.drawHoveringText(I18n.format("necalc.gui.recipe.confirm"), mouseX, mouseY);
			return;
		}
		if (mouseX >= this.gx + 32 && mouseX < this.gx + 32 + BUTTON_SIZE
					&& mouseY >= this.buttonY && mouseY < this.buttonY + BUTTON_SIZE) {
			this.drawHoveringText(I18n.format("necalc.gui.recipe.cancel"), mouseX, mouseY);
			return;
		}
		if (!this.isNewRecipe && mouseX >= this.gx + 52 && mouseX < this.gx + 52 + BUTTON_SIZE
					&& mouseY >= this.buttonY && mouseY < this.buttonY + BUTTON_SIZE) {
			this.drawHoveringText(I18n.format("necalc.gui.recipe.delete"), mouseX, mouseY);
			return;
		}


		super.renderHoveredToolTip(mouseX, mouseY);
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		super.drawScreen(mouseX, mouseY, partialTicks);
		this.renderHoveredToolTip(mouseX, mouseY);
	}

	@Override
	public void updateScreen() {
		super.updateScreen();
		this.timeInputField.updateCursorCounter();
		this.editOverlay.updateCursorCounter();
	}

	@Override
	public void keyTyped(char typedChar, int keyCode) throws IOException {
		if (this.editOverlay.keyTyped(typedChar, keyCode)) return;

		if (Character.isDigit(typedChar) || keyCode == Keyboard.KEY_BACK || keyCode == Keyboard.KEY_DELETE || keyCode == Keyboard.KEY_LEFT || keyCode == Keyboard.KEY_RIGHT || keyCode == Keyboard.KEY_ESCAPE) {
			if (this.timeInputField.textboxKeyTyped(typedChar, keyCode)) return;
		} else if (this.timeInputField.isFocused()) {
			boolean ctrlA = keyCode == Keyboard.KEY_A && (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL));
			boolean ctrlC = keyCode == Keyboard.KEY_C && (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL));
			boolean ctrlV = keyCode == Keyboard.KEY_V && (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL));
			boolean ctrlX = keyCode == Keyboard.KEY_X && (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL));

			if (ctrlA) {
				this.timeInputField.setCursorPositionZero();
				this.timeInputField.setSelectionPos(this.timeInputField.getText().length());
			} else if (ctrlC) {
				String selectedText = this.timeInputField.getSelectedText();
				if (!selectedText.isEmpty()) {
					GuiScreen.setClipboardString(selectedText);
				}
			} else if (ctrlV) {
				String clipboardText = GuiScreen.getClipboardString();
				if (clipboardText != null && !clipboardText.isEmpty()) {
					String sanitised = clipboardText.replaceAll("[^0-9]", "");
					this.timeInputField.writeText(sanitised);
				}
			} else if (ctrlX) {
				String selectedText = this.timeInputField.getSelectedText();
				if (!selectedText.isEmpty()) {
					GuiScreen.setClipboardString(selectedText);
					this.timeInputField.writeText("");
				}
			}
		}
		if (keyCode == Keyboard.KEY_ESCAPE) {
			mc.displayGuiScreen(parent);
			return;
		}
		super.keyTyped(typedChar, keyCode);
	}

	@Override
	public void handleMouseInput() throws IOException {
		int scroll = Mouse.getEventDWheel();
		if (scroll != 0) {
			int mouseX = Mouse.getEventX() * this.width / this.mc.displayWidth;
			int mouseY = this.height - Mouse.getEventY() * this.height / this.mc.displayHeight - 1;

			boolean shiftPressed = Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
			boolean ctrlPressed = Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL);

			int inputSlot = getInputSlotAt(mouseX, mouseY);
			int outputSlot = getOutputSlotAt(mouseX, mouseY);

			if (inputSlot != -1 && !editOverlay.isOpen()) {
				if (shiftPressed && ctrlPressed) {
					if (scroll > 0) {
						RecipeState.alterInput(inputSlot, Ingredients.EMPTY, 0, 2);
					} else {
						RecipeState.alterInput(inputSlot, Ingredients.EMPTY, 0, 0.5);
					}
					return;
				} else if (shiftPressed) {
					if (scroll > 0) {
						RecipeState.alterInput(inputSlot, Ingredients.EMPTY, 1, 1);
					} else {
						RecipeState.alterInput(inputSlot, Ingredients.EMPTY, -1, 1);
					}
					return;
				}
			}
			if (outputSlot != -1 && !editOverlay.isOpen()) {
				if (shiftPressed && ctrlPressed) {
					if (scroll > 0) {
						RecipeState.alterOutput(outputSlot, Ingredients.EMPTY, 0, 2);
					} else {
						RecipeState.alterOutput(outputSlot, Ingredients.EMPTY, 0, 0.5);
					}
					return;
				} else if (shiftPressed) {
					if (scroll > 0) {
						RecipeState.alterOutput(outputSlot, Ingredients.EMPTY, 1, 1);
					} else {
						RecipeState.alterOutput(outputSlot, Ingredients.EMPTY, -1, 1);
					}
					return;
				}
			}

			if (mouseX >= this.gx + 8 && mouseX < this.gx + GUI_WIDTH - 8
					&& mouseY >= this.gy + TAB_H + 16 && mouseY < this.gy + TAB_H + 65) {
				int scrollRows = Math.max(0, RecipeState.getInputRows() - IO_ROWS);
				if (scrollRows <= 0) return;
				if (scroll > 0) {
					this.inputScrollRow = Math.max(0, this.inputScrollRow - 1);
				} else {
					this.inputScrollRow = Math.min(this.inputScrollRow + 1, Math.max(0, RecipeState.getInputRows() - IO_ROWS));
				}
				this.inputScrollPercent = (float) this.inputScrollRow / (RecipeState.getInputRows() - IO_ROWS);
				return;
			}
			if (mouseX >= this.gx + 8 && mouseX < this.gx + GUI_WIDTH - 8
					&& mouseY >= this.gy + TAB_H + 94 && mouseY < this.gy + TAB_H + 143) {
				int scrollRows = Math.max(0, RecipeState.getOutputRows() - IO_ROWS);
				if (scrollRows <= 0) return;
				if (scroll > 0) {
					this.outputScrollRow = Math.max(0, this.outputScrollRow - 1);
				} else {
					this.outputScrollRow = Math.min(this.outputScrollRow + 1, Math.max(0, RecipeState.getOutputRows() - IO_ROWS));
				}
				this.outputScrollPercent = (float) this.outputScrollRow / (RecipeState.getOutputRows() - IO_ROWS);
				return;
			}
		}
		super.handleMouseInput();
	}

	private void drawInputScrollBar() {
		int totalRows = RecipeState.getInputRows();
		int sbX = this.gx + 159;
		int sbY = this.gy + TAB_H + 30;
		int width = 12;
		int height = 34;
		if (totalRows <= IO_ROWS) {
			this.inputScrollRow = 0;
			this.inputScrollPercent = 0.0f;
		}
		drawScrollbar(sbX, sbY, width, height, this.inputScrollPercent, totalRows > IO_ROWS);
	}

	private void drawOutputScrollBar() {
		int totalRows = RecipeState.getOutputRows();
		int sbX = this.gx + 159;
		int sbY = this.gy + TAB_H + 108;
		int width = 12;
		int height = 34;
		if (totalRows <= IO_ROWS) {
			this.outputScrollRow = 0;
			this.outputScrollPercent = 0.0f;
		}
		drawScrollbar(sbX, sbY, width, height, this.outputScrollPercent, totalRows > IO_ROWS);
	}

	@Override
	public void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {

		if (this.editOverlay.mouseClicked(mouseX, mouseY, mouseButton)) return;

		for (int i = 0; i < TAB_COUNT; i++) {
			int tx = gx + TAB_LEFT_PAD + i * (TAB_W + 2);
			if (mouseX >= tx && mouseX < tx + TAB_W && mouseY >= gy + 2 && mouseY < gy + 2 + TAB_H) {
				onTabClicked(i);
				return;
			}
		}

		if (mouseX >= timeInputField.x && mouseX < timeInputField.x + timeInputField.width
				&& mouseY >= timeInputField.y && mouseY < timeInputField.y + timeInputField.height) {
			if (mouseButton == 1) {
				this.timeInputField.setText("");
				this.timeInputField.setFocused(true);
			} else {
				this.timeInputField.mouseClicked(mouseX, mouseY, mouseButton);
			}
			return;
		}
		if (this.timeInputField.mouseClicked(mouseX, mouseY, mouseButton)) return;

		// Inputs
		int inputSlot = getInputSlotAt(mouseX, mouseY);
		if (inputSlot != -1) {
			if (editOverlay.isOpen()) return;
			Ingredients heldItem = IngredientManager.of(mc.player.inventory.getItemStack());
			if (mouseButton == 0) {
				RecipeState.setInput(inputSlot, heldItem);
			} else if (mouseButton == 1) {
				Ingredients currentIng = RecipeState.getInput(inputSlot);
				if (!heldItem.isEmpty() && 
						(currentIng.isEmpty() || currentIng.equals(heldItem))) {
					RecipeState.alterInput(inputSlot, heldItem, 1, 1);
				}
			} else if (mouseButton == 2) {
				if (!RecipeState.getInput(inputSlot).isEmpty()) {
					int slotScreenX = this.gx + 12 + (inputSlot % SLOTS_PER_ROW) * SLOT_SIZE;
					int slotScreenY = this.inputGrid + (inputSlot / SLOTS_PER_ROW - this.inputScrollRow) * SLOT_SIZE;
					this.draggingInputScroll = false;
					this.editOverlay.openInputSlot(inputSlot, slotScreenX, slotScreenY);
				}
			}
			return;
		}

		// Machine
		if (mouseX >= this.gx + 12 && mouseX < this.gx + 12 + SLOT_SIZE
					&& mouseY >= this.machineY && mouseY < this.machineY + SLOT_SIZE) {
			if (editOverlay.isOpen()) return;
			Ingredients heldItem = IngredientManager.of(mc.player.inventory.getItemStack());
			if (mouseButton == 0) {
				RecipeState.setMachine(heldItem);
			}
			return;
		}

		// Outputs
		int outputSlot = getOutputSlotAt(mouseX, mouseY);
		if (outputSlot != -1) {
			if (editOverlay.isOpen()) return;
			Ingredients heldItem = IngredientManager.of(mc.player.inventory.getItemStack());
			if (mouseButton == 0) {
				RecipeState.setOutput(outputSlot, heldItem);
			} else if (mouseButton == 1) {
				Ingredients currentIng = RecipeState.getOutput(outputSlot);
				if (!heldItem.isEmpty() && 
						(currentIng.isEmpty() || currentIng.equals(heldItem))) {
					RecipeState.alterOutput(outputSlot, heldItem, 1, 1);
				}
			} else if (mouseButton == 2) {
				if (!RecipeState.getOutput(outputSlot).isEmpty()) {
					int slotScreenX = this.gx + 12 + (outputSlot % SLOTS_PER_ROW) * SLOT_SIZE;
					int slotScreenY = this.outputGrid + (outputSlot / SLOTS_PER_ROW - this.outputScrollRow) * SLOT_SIZE;
					this.draggingOutputScroll = false;
					this.editOverlay.openOutputSlot(outputSlot, slotScreenX, slotScreenY);
				}
			}
			return;
		}

		// Buttons
		if (mouseX >= this.gx + 12 && mouseX < this.gx + 12 + BUTTON_SIZE
					&& mouseY >= this.buttonY && mouseY < this.buttonY + BUTTON_SIZE) {
			RecipeState.confirmRecipe(this.timeInputField.getText().isEmpty() ? 1 : Integer.parseInt(this.timeInputField.getText()));
			mc.displayGuiScreen(parent);
		}
		if (mouseX >= this.gx + 32 && mouseX < this.gx + 32 + BUTTON_SIZE
					&& mouseY >= this.buttonY && mouseY < this.buttonY + BUTTON_SIZE) {
			mc.displayGuiScreen(parent);
			return;
		}
		if (!this.isNewRecipe && mouseX >= this.gx + 52 && mouseX < this.gx + 52 + BUTTON_SIZE
					&& mouseY >= this.buttonY && mouseY < this.buttonY + BUTTON_SIZE) {
			RecipeState.deleteRecipe();
			mc.displayGuiScreen(parent);
			return;
		}

		// input scroll
		if (mouseX >= this.gx + 158 && mouseX < this.gx + 172
					&& mouseY >= this.gy + TAB_H + 29 && mouseY < this.gy + TAB_H + 65) {
			if (mouseButton == 0) {
				this.draggingInputScroll = true;
				this.inputScrollPercent = updateScroll(mouseY, this.gy + TAB_H + 29, 36);
				this.inputScrollRow = (int) (this.inputScrollPercent * Math.max(0, RecipeState.getInputRows() - IO_ROWS));
			}
			return;
		}

		// output scroll
		if (mouseX >= this.gx + 158 && mouseX < this.gx + 172
					&& mouseY >= this.gy + TAB_H + 107 && mouseY < this.gy + TAB_H + 143) {
			if (mouseButton == 0) {
				this.draggingOutputScroll = true;
				this.outputScrollPercent = updateScroll(mouseY, this.gy + TAB_H + 107, 36);
				this.outputScrollRow = (int) (this.outputScrollPercent * Math.max(0, RecipeState.getOutputRows() - IO_ROWS));
			}
			return;
		}
		super.mouseClicked(mouseX, mouseY, mouseButton);
	}

	@Override
	public void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
		if (this.draggingInputScroll) {
			this.inputScrollPercent = updateScroll(mouseY, this.gy + TAB_H + 29, 36);
			this.inputScrollRow = (int) (this.inputScrollPercent * Math.max(0, RecipeState.getInputRows() - IO_ROWS));
			return;
		}
		if (this.draggingOutputScroll) {
			this.outputScrollPercent = updateScroll(mouseY, this.gy + TAB_H + 107, 36);
			this.outputScrollRow = (int) (this.outputScrollPercent * Math.max(0, RecipeState.getOutputRows() - IO_ROWS));
			return;
		}
		super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
	}

	@Override
	public void mouseReleased(int mouseX, int mouseY, int state) {
		if (this.draggingInputScroll) {
			this.draggingInputScroll = false;
			return;
		}
		if (this.draggingOutputScroll) {
			this.draggingOutputScroll = false;
			return;
		}
		super.mouseReleased(mouseX, mouseY, state);
	}


	// Helper functions
	private void onTabClicked(int index) {
		switch (index) {
			case 0:
				this.editOverlay.close();
				mc.displayGuiScreen(new GuiProductionCalc(this.playerInv));
				break;
			case 1:
				this.editOverlay.close();
				mc.displayGuiScreen(new GuiFlowChart(playerInv));
				break;
			case 2:
				this.editOverlay.close();
				mc.displayGuiScreen(new GuiManageRecipes(this.playerInv));
				break;
			case 3:
				this.editOverlay.close();
				mc.displayGuiScreen(new GuiManageMachines(this.playerInv));
				break;
			case 4:
				break;
		}
	}

	private int getInputSlotAt(int mouseX, int mouseY) {
		if (mouseY < this.inputGrid) return -1;
		int row = (mouseY - this.inputGrid) / SLOT_SIZE;
		int col = (mouseX - (this.gx + 12)) / SLOT_SIZE;
		if (row < 0 || row >= IO_ROWS || col < 0 || col >= SLOTS_PER_ROW) {
			return -1;
		}
		return (row + this.inputScrollRow) * SLOTS_PER_ROW + col;
	}

	private int getOutputSlotAt(int mouseX, int mouseY) {
		if (mouseY < this.outputGrid) return -1;
		int row = (mouseY - this.outputGrid) / SLOT_SIZE;
		int col = (mouseX - (this.gx + 12)) / SLOT_SIZE;
		if (row < 0 || row >= IO_ROWS || col < 0 || col >= SLOTS_PER_ROW) {
			return -1;
		}
		return (row + this.outputScrollRow) * SLOTS_PER_ROW + col;
	}

	public int getInputScrollRow() {
		return this.inputScrollRow;
	}

	public boolean isCountEditorOpen() {
		return editOverlay.isOpen();
	}

	public GuiCommon getParentGui() {
		return parent;
	}

	public int getOutputScrollRow() {
		return this.outputScrollRow;
	}

	public Rectangle getInputSlotArea(int visRow, int col) {
		int x = this.gx + 12 + col * SLOT_SIZE;
		int y = this.inputGrid + visRow * SLOT_SIZE;
		return new Rectangle(x, y, SLOT_SIZE, SLOT_SIZE);
	}

	public Rectangle getMachineSlotArea() {
		int x = this.gx + 12;
		int y = this.machineY;
		return new Rectangle(x, y, SLOT_SIZE, SLOT_SIZE);
	}

	public Rectangle getOutputSlotArea(int visRow, int col) {
		int x = this.gx + 12 + col * SLOT_SIZE;
		int y = this.outputGrid + visRow * SLOT_SIZE;
		return new Rectangle(x, y, SLOT_SIZE, SLOT_SIZE);
	}

	@Override
	public Ingredients getHoveredStack(int mouseX, int mouseY) {
		int inputSlot = getInputSlotAt(mouseX, mouseY);
		if (inputSlot != -1) {
			return RecipeState.getInput(inputSlot);
		}
		if (mouseX >= this.gx + 12 && mouseX < this.gx + 12 + SLOT_SIZE
					&& mouseY >= this.machineY && mouseY < this.machineY + SLOT_SIZE) {
			return RecipeState.getMachine();
		}
		int outputSlot = getOutputSlotAt(mouseX, mouseY);
		if (outputSlot != -1) {
			return RecipeState.getOutput(outputSlot);
		}
		return Ingredients.EMPTY;
	}
}
