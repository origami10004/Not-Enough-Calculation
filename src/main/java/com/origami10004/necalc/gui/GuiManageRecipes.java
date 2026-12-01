package com.origami10004.necalc.gui;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;

import java.awt.Rectangle;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.input.Mouse;

import com.origami10004.necalc.data.RecipeEntry;
import com.origami10004.necalc.data.RecipeState;
import com.origami10004.necalc.data.ingredient.Ingredients;
import com.origami10004.necalc.proxy.ClientProxy;

public class GuiManageRecipes extends GuiCommon{
	// GUI textures
	private static final ResourceLocation BG_TEXTURE = new ResourceLocation("necalc", "textures/gui/recipe_list.png");

	// constants for GUI layout
	private static final int GUI_WIDTH = 195;
	private static final int GUI_HEIGHT = 168;
	private static final int SLOT_SIZE = 18;
	private static final int ROWS = 8;
	private static final int COLS = 9;
	private static final int TOOLTIP_INGREDIENT_LIMIT = 4;
	private static final int TOOLTIP_MAX_WIDTH = 260;
	private static final int SEARCH_BOX_WIDTH = 100;
	private static final int SEARCH_BOX_HEIGHT = 97;
	private static final int SEARCH_FIELD_HEIGHT = 14;

	@Override
	protected int getActiveTab() {
		return 2;
	}

	// instance variables
	private int gx, gy;
	private int tableY;
	private int scrollRow = 0;
	private float scrollPercent = 0.0f;
	private boolean draggingScroll = false;
	private boolean isSearching = false;
	private GuiTextField searchInputField;
	private GuiTextField searchMachineField;
	private GuiTextField searchOutputField;

	public GuiManageRecipes(InventoryPlayer playerInv) {
		super(new NecalcContainer(playerInv, false, 0, 0));
		this.playerInv = playerInv;
		ClientProxy.lastOpenedGui = this;
	}

	@Override
	public void initGui() {
		this.xSize = GUI_WIDTH;
		this.ySize = GUI_HEIGHT + TAB_H;
		super.initGui();
		this.gx = guiLeft;
		this.gy = guiTop;
		if (this.searchInputField == null) {
			this.searchInputField = new GuiTextField(0, this.fontRenderer, this.gx + GUI_WIDTH + 8, this.gy + TAB_H + 17, SEARCH_BOX_WIDTH - 16, SEARCH_FIELD_HEIGHT);
			this.searchInputField.setFocused(false);
		} else {
			this.searchInputField.x = this.gx + GUI_WIDTH + 8;
			this.searchInputField.y = this.gy + TAB_H + 17;
		}
		if (this.searchMachineField == null) {
			this.searchMachineField = new GuiTextField(1, this.fontRenderer, this.gx + GUI_WIDTH + 8, this.gy + TAB_H + 47, SEARCH_BOX_WIDTH - 16, SEARCH_FIELD_HEIGHT);
			this.searchMachineField.setFocused(false);
		} else {
			this.searchMachineField.x = this.gx + GUI_WIDTH + 8;
			this.searchMachineField.y = this.gy + TAB_H + 47;
		}
		if (this.searchOutputField == null) {
			this.searchOutputField = new GuiTextField(2, this.fontRenderer, this.gx + GUI_WIDTH + 8, this.gy + TAB_H + 77, SEARCH_BOX_WIDTH - 16, SEARCH_FIELD_HEIGHT);
			this.searchOutputField.setFocused(false);
		} else {
			this.searchOutputField.x = this.gx + GUI_WIDTH + 8;
			this.searchOutputField.y = this.gy + TAB_H + 77;
		}
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
		this.drawDefaultBackground();
		this.mc.getTextureManager().bindTexture(BG_TEXTURE);
		drawModalRectWithCustomSizedTexture(this.gx, this.gy + TAB_H, 0, 0, GUI_WIDTH, GUI_HEIGHT, GUI_WIDTH, GUI_HEIGHT);
		drawTabStrip(this.gx, this.gy);

		int curY = this.gy + TAB_H;

		this.fontRenderer.drawString(I18n.format("necalc.gui.recipe_manager"), this.gx + 8, curY + 6, 0xFF000000);
		curY += 17;

		this.tableY = curY;
		for (int row = 0; row < ROWS; row++) {
			for (int col = 0; col < COLS; col++) {
				int index = (row + this.scrollRow) * COLS + col;
				int slotX = this.gx + 8 + col * SLOT_SIZE;
				int slotY = curY + row * SLOT_SIZE;
				drawItemSlot(slotX, slotY);

				RecipeEntry recipe = getFilteredRecipe(index);
				if (recipe != RecipeEntry.EMPTY) {
					Ingredients output = recipe.getOutputs().get(0);
					output.render(this, slotX + 1, slotY + 1);
				}
			}
		}
		drawRecipeScrollBar();

		if (this.isSearching) {
			drawRectPanel(this.gx + GUI_WIDTH, this.gy + TAB_H, SEARCH_BOX_WIDTH, SEARCH_BOX_HEIGHT);
			int searchX = this.gx + GUI_WIDTH;
			int searchY = this.gy + TAB_H;
			
			this.fontRenderer.drawString(I18n.format("necalc.gui.recipe.input"), searchX + 8, searchY + 6, 0xFF000000);
			searchY += 17;

			this.searchInputField.x = searchX + 8;
			this.searchInputField.y = searchY;
			this.searchInputField.drawTextBox();
			searchY += 19;

			this.fontRenderer.drawString(I18n.format("necalc.gui.recipe.machine"), searchX + 8, searchY, 0xFF000000);
			searchY += 11;

			this.searchMachineField.x = searchX + 8;
			this.searchMachineField.y = searchY;
			this.searchMachineField.drawTextBox();
			searchY += 19;

			this.fontRenderer.drawString(I18n.format("necalc.gui.recipe.output"), searchX + 8, searchY, 0xFF000000);
			searchY += 11;

			this.searchOutputField.x = searchX + 8;
			this.searchOutputField.y = searchY;
			this.searchOutputField.drawTextBox();
		}
	}

	@Override
	public void renderHoveredToolTip(int mouseX, int mouseY) {
		
		drawTabTooltips(mouseX, mouseY, this.gx, this.gy);

		int recipe = getRecipeAt(mouseX, mouseY);
		if (recipe != -1) {
			RecipeEntry entry = getFilteredRecipe(recipe);
			if (entry != RecipeEntry.EMPTY) {
				drawHoveringText(buildRecipeTooltip(entry), mouseX, mouseY);
			}
		}
		
		if (mouseX >= this.gx + 175 && mouseX < this.gx + 187 && mouseY >= this.gy + TAB_H + 4 && mouseY < this.gy + TAB_H + 16) {
			drawHoveringText(I18n.format("necalc.gui.search"), mouseX, mouseY);
		}
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		super.drawScreen(mouseX, mouseY, partialTicks);
		this.renderHoveredToolTip(mouseX, mouseY);
	}

	@Override 
	public void updateScreen() {
		super.updateScreen();
		if (this.isSearching) {
			this.searchInputField.updateCursorCounter();
			this.searchMachineField.updateCursorCounter();
			this.searchOutputField.updateCursorCounter();
		}
	}

	@Override
	public void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		for (int i = 0; i < TAB_COUNT; i++) {
			int tx = gx + TAB_LEFT_PAD + i * (TAB_W + 2);
			if (mouseX >= tx && mouseX < tx + TAB_W && mouseY >= gy + 2 && mouseY < gy + 2 + TAB_H) {
				onTabClicked(i);
				return;
			}
		}

		int recipe = getRecipeAt(mouseX, mouseY);
		if (recipe != -1) {
			RecipeEntry entry = getFilteredRecipe(recipe);
			if (entry != RecipeEntry.EMPTY) {
				RecipeState.stageRecipe(entry);
				mc.displayGuiScreen(new GuiRecipeEditor(this.playerInv, this, false));
			}
		}

		if (mouseX >= this.gx + 174 && mouseX < this.gx + 188 && mouseY >= this.gy + TAB_H + 17 && mouseY < this.gy + TAB_H + 161) {
			if (mouseButton == 0) {
				this.draggingScroll = true;
				this.scrollPercent = updateScroll(mouseY, this.gy + TAB_H + 17, 144);
				int scrollRows = getFilteredScrollRows();
				this.scrollRow = (int) (this.scrollPercent * scrollRows);
			}
			return;
		}

		if (mouseX >= this.gx + 175 && mouseX < this.gx + 187 && mouseY >= this.gy + TAB_H + 4 && mouseY < this.gy + TAB_H + 161) {
			this.isSearching = !this.isSearching;
		}

		if (this.isSearching) {
			this.searchInputField.mouseClicked(mouseX, mouseY, mouseButton);
			this.searchMachineField.mouseClicked(mouseX, mouseY, mouseButton);
			this.searchOutputField.mouseClicked(mouseX, mouseY, mouseButton);
			if (this.searchInputField.isFocused()) {
				if (mouseButton == 1) {
					this.searchInputField.setText("");
				}
				return;
			}
			if (this.searchMachineField.isFocused()) {
				if (mouseButton == 1) {
					this.searchMachineField.setText("");
				}
				return;
			}
			if (this.searchOutputField.isFocused()) {
				if (mouseButton == 1) {
					this.searchOutputField.setText("");
				}
				return;
			}
		}

		super.mouseClicked(mouseX, mouseY, mouseButton);
	}

	@Override
	public void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
		if (this.draggingScroll) {
			this.scrollPercent = updateScroll(mouseY, this.gy + TAB_H + 17, 144);
			int scrollRows = getFilteredScrollRows();
			this.scrollRow = (int) (this.scrollPercent * scrollRows);
			return;
		}
		super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
	}

	@Override
	public void mouseReleased(int mouseX, int mouseY, int state) {
		this.draggingScroll = false;
		super.mouseReleased(mouseX, mouseY, state);
	}

	@Override
	public void handleMouseInput() throws IOException {
		int scroll = Mouse.getEventDWheel();
		if (scroll != 0) {
			int scrollRows = getFilteredScrollRows();
			if (scrollRows <= 0) return;
			if (scroll > 0) {
				this.scrollRow = Math.max(0, this.scrollRow - 1);
			} else {
				this.scrollRow = Math.min(scrollRows, this.scrollRow + 1);
			}
			this.scrollPercent = (float) this.scrollRow / scrollRows;
			return;
		}
		super.handleMouseInput();
	}

	private void drawRecipeScrollBar() {
		int scrollRows = getFilteredScrollRows();

		int sbX = this.gx + 175;
		int sbY = this.gy + TAB_H + 18;
		int width = 12;
		int height = 142;
		if (scrollRows == 0) {
			this.scrollPercent = 0.0f;
			this.scrollRow = 0;
		}

		drawScrollbar(sbX, sbY, width, height, this.scrollPercent, scrollRows > 0);
	}

	@Override 
	public void keyTyped(char typedChar, int keyCode) throws IOException {
		if (this.isSearching) {
			if (this.searchInputField.isFocused()) {
				this.searchInputField.textboxKeyTyped(typedChar, keyCode);
				return;
			}
			if (this.searchMachineField.isFocused()) {
				this.searchMachineField.textboxKeyTyped(typedChar, keyCode);
				return;
			}
			if (this.searchOutputField.isFocused()) {
				this.searchOutputField.textboxKeyTyped(typedChar, keyCode);
				return;
			}
		}
		super.keyTyped(typedChar, keyCode);
	}


	// Helper functions
	private RecipeEntry getFilteredRecipe(int index) {
		return RecipeState.getFilteredRecipe(index, this.searchInputField.getText(),
				this.searchMachineField.getText(), this.searchOutputField.getText());
	}

	private int getFilteredScrollRows() {
		int count = RecipeState.getFilteredRecipeCount(this.searchInputField.getText(),
				this.searchMachineField.getText(), this.searchOutputField.getText());
		return Math.max(0, (count + COLS - 1) / COLS - ROWS);
	}

	private List<String> buildRecipeTooltip(RecipeEntry recipe) {
		List<String> tooltip = new ArrayList<>();
		appendIngredientTooltip(tooltip, I18n.format("necalc.gui.recipe.input"),
				TextFormatting.BLUE, recipe.getInputs());
		tooltip.add("");
		appendIngredientTooltip(tooltip, I18n.format("necalc.gui.recipe.output"),
				TextFormatting.GOLD, recipe.getOutputs());
		return tooltip;
	}

	private void appendIngredientTooltip(List<String> tooltip, String heading,
			TextFormatting colour, List<Ingredients> ingredients) {
		tooltip.add(colour + heading);
		if (ingredients.isEmpty()) {
			tooltip.add(TextFormatting.GRAY + I18n.format("necalc.gui.recipe_tooltip.none"));
			return;
		}

		int maxWidth = Math.max(1, Math.min(TOOLTIP_MAX_WIDTH, this.width - 24));
		int limit = Math.min(ingredients.size(), TOOLTIP_INGREDIENT_LIMIT);
		for (int i = 0; i < limit; i++) {
			Ingredients ingredient = ingredients.get(i);
			String line = TextFormatting.GRAY + ingredient.formatValue() + " x "
					+ TextFormatting.WHITE + ingredient.getDisplayName();
			if (this.fontRenderer.getStringWidth(line) > maxWidth) {
				line = this.fontRenderer.trimStringToWidth(line,
						Math.max(0, maxWidth - this.fontRenderer.getStringWidth("..."))) + "...";
			}
			tooltip.add(line);
		}
		if (ingredients.size() > limit) {
			tooltip.add(TextFormatting.GRAY + I18n.format("necalc.gui.recipe_tooltip.more",
					ingredients.size() - limit));
		}
	}

	private void onTabClicked(int tabIndex) {
		switch (tabIndex) {
			case 0:
				mc.displayGuiScreen(new GuiProductionCalc(this.playerInv));
				break;
			case 1:
				mc.displayGuiScreen(new GuiFlowChart(this.playerInv));
				break;
			case 2:
				break;
			case 3:
				mc.displayGuiScreen(new GuiManageMachines(this.playerInv));
				break;
			case 4:
				RecipeState.reset();
				mc.displayGuiScreen(new GuiRecipeEditor(this.playerInv, this, true));
				break;
		}
	}

	private int getRecipeAt(int mouseX, int mouseY) {
		if (mouseY < this.tableY) return -1;
		int row = (mouseY - this.tableY) / SLOT_SIZE;
		int col = (mouseX - this.gx - 8) / SLOT_SIZE;
		if (row < 0 || row >= ROWS || col < 0 || col >= COLS) {
			return -1;
		}
		return (row + this.scrollRow) * COLS + col;
	}

	@Override
	public Ingredients getHoveredStack(int mouseX, int mouseY) {
		int recipe = getRecipeAt(mouseX, mouseY);
		if (recipe != -1) {
			RecipeEntry entry = getFilteredRecipe(recipe);
			if (entry != RecipeEntry.EMPTY) {
				return entry.getOutputs().get(0);
			}
		}
		return Ingredients.EMPTY;
	}

	@Override
	public List<Rectangle> getExtraGuiArea() {
		if (this.isSearching) {
			List<Rectangle> res = new ArrayList<>();
			res.add(new Rectangle(this.gx + GUI_WIDTH, this.gy + TAB_H, SEARCH_BOX_WIDTH, SEARCH_BOX_HEIGHT));
			return res;
		}
		return null;
	}
}
