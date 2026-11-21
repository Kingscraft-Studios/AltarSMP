package net.kingscraft.zenixmc.altarsmp.weapon.crazy;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kingscraft.zenixmc.altarsmp.core.CooldownManager;
import net.kingscraft.zenixmc.altarsmp.weapon.illusion.IllusionWandAbility;
import net.kingscraft.zenixmc.altarsmp.item.CustomItem;

public class CrazySelectorMenuListener implements Listener {
  public static Component MENU_TITLE = Component.text("Legendaries", NamedTextColor.GOLD);

  public static ItemStack createCrazySelectorItem() {
    ItemStack itemStack = new ItemStack(Material.CLAY_BALL);
    ItemMeta itemMeta = itemStack.getItemMeta();
    CustomModelDataComponent modelData = itemMeta.getCustomModelDataComponent();
    modelData.setFloats(List.of(4.0F));
    itemMeta.setCustomModelDataComponent(modelData);
    itemMeta.displayName(Component.text("Crazy Selector", NamedTextColor.GOLD, TextDecoration.BOLD));
    itemMeta.setUnbreakable(true);
    ArrayList<Component> arrayList = new ArrayList<>();
    arrayList.add(Component.text("Right-Click to select a legendary!", NamedTextColor.GRAY));
    itemMeta.lore(arrayList);
    itemStack.setItemMeta(itemMeta);
    return itemStack;
  }

  @EventHandler
  public void onSelectorInteract(PlayerInteractEvent paramPlayerInteractEvent) {
    {
      if (paramPlayerInteractEvent.getAction().isRightClick())
        {
          if (paramPlayerInteractEvent.getPlayer().getInventory().getItemInMainHand().isSimilar(createCrazySelectorItem())) {
            paramPlayerInteractEvent.getPlayer().getInventory().getItemInMainHand().setAmount(paramPlayerInteractEvent.getPlayer().getInventory().getItemInMainHand().getAmount() - 1);
            openLegendarySelectionMenu(paramPlayerInteractEvent.getPlayer());
            CooldownManager.setCooldown(paramPlayerInteractEvent.getPlayer().getUniqueId(), "open", 2.147483647E9D);
          } 
        }}}

  @EventHandler
  public void onMenuClose(InventoryCloseEvent paramInventoryCloseEvent) {
    HumanEntity humanEntity = paramInventoryCloseEvent.getPlayer();
    if (humanEntity instanceof Player player) {
      {
        if (paramInventoryCloseEvent.getView().title().equals(MENU_TITLE))
          {
            if (CooldownManager.isOnCooldown(player.getUniqueId(), "open"))
              player.getInventory().addItem(createCrazySelectorItem());
          }
      }
    }
  }

  public void openLegendarySelectionMenu(Player paramPlayer) {
    Inventory inventory = Bukkit.createInventory(paramPlayer, 27, MENU_TITLE);
    List<ItemStack> list = CustomItem.getRollingDropItems();
    for (ItemStack itemStack : list) {
      inventory.addItem(itemStack);
    } 
    paramPlayer.openInventory(inventory);
  }

  @EventHandler
  public void onMenuClick(InventoryClickEvent paramInventoryClickEvent) {
    HumanEntity humanEntity = paramInventoryClickEvent.getWhoClicked();
    if (humanEntity instanceof Player player) {
      {
        if (paramInventoryClickEvent.getView().title().equals(MENU_TITLE)) {
          {
            if (paramInventoryClickEvent.getClickedInventory() != paramInventoryClickEvent.getView().getTopInventory())
              return; 
          }paramInventoryClickEvent.setCancelled(true);
          ItemStack itemStack = paramInventoryClickEvent.getCurrentItem();
          {
            if (itemStack == null)
              return; 
          }{
            if (CustomItem.fromItem(itemStack) == CustomItem.ILLUSION_WAND) {
              // The menu item comes from CustomItem's cached stack. Clone it first
              // so the WARDEN capture never leaks into every future wand.
              itemStack = itemStack.clone();
              IllusionWandAbility.storeCapturedMobOnItem(player, itemStack, EntityType.WARDEN);
            }
          }player.getInventory().addItem(itemStack);
          CooldownManager.setCooldown(player.getUniqueId(), "open", 0.0D);
          player.closeInventory();
          player.playSound(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0F, 1.0F);
        } 
      }} 
  }



}
