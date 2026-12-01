package net.kingscraft.zenixmc.altarsmp.core.luckperms;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.kingscraft.zenixmc.altarsmp.AltarSMP;
import net.kingscraft.zenixmc.altarsmp.vampire.VampireEventManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

/**
 * Optional LuckPerms integration using JVM reflection only.
 *
 * <p>No LuckPerms classes are referenced at compile time. Every API call is resolved against the
 * LuckPerms plugin classloader, so a missing, old, or incompatible version simply disables the
 * hook instead of crashing the server. When enabled, AltarSMP publishes the player's type as a
 * {@code altarsmp-type} context and transient meta value, and leaves tab/chat/nametag styling to
 * LuckPerms.
 */
public final class LuckPermsHook {
  public static final String TYPE_KEY = "altarsmp-type";

  private static boolean configured;
  private static boolean available;
  private static boolean warned;

  private static ClassLoader luckPermsLoader;
  private static Object userManager;
  private static Object contextManager;
  private static Class<?> calculatorClass;
  private static Class<?> nodeClass;
  private static Class<?> metaNodeClass;
  private static Object calculatorProxy;
  private static Object emptyContextSet;

  private LuckPermsHook() {
  }

  /** Called once during plugin enable. */
  public static void init() {
    reload();
  }

  /** Re-reads the config key and re-registers the hook. Safe to call repeatedly. */
  public static void reload() {
    if (available) {
      for (Player player : Bukkit.getOnlinePlayers()) {
        removeType(player);
      }
    }
    unregisterCalculator();
    clearBukkitOverrides();

    luckPermsLoader = null;
    userManager = null;
    contextManager = null;
    calculatorClass = null;
    nodeClass = null;
    metaNodeClass = null;
    calculatorProxy = null;
    emptyContextSet = null;
    available = false;

    configured = AltarSMP.getInstance().getConfig().getBoolean("hooks.luckperms", false);
    if (!configured) {
      return;
    }

    Plugin plugin = Bukkit.getPluginManager().getPlugin("LuckPerms");
    if (plugin == null) {
      warn("hooks.luckperms is true but LuckPerms is not installed; using built-in name styling.");
      return;
    }

    try {
      luckPermsLoader = plugin.getClass().getClassLoader();
      Class<?> provider = Class.forName("net.luckperms.api.LuckPermsProvider", true, luckPermsLoader);
      Object luckPerms = provider.getMethod("get").invoke(null);

      contextManager = invoke(luckPerms, "getContextManager");
      userManager = invoke(luckPerms, "getUserManager");
      calculatorClass = Class.forName("net.luckperms.api.context.ContextCalculator", true, luckPermsLoader);
      nodeClass = Class.forName("net.luckperms.api.node.Node", true, luckPermsLoader);
      metaNodeClass = Class.forName("net.luckperms.api.node.types.MetaNode", true, luckPermsLoader);

      Object factory = invoke(contextManager, "getContextSetFactory");
      if (factory != null) {
        emptyContextSet = invoke(factory, "immutableEmpty");
      }

      calculatorProxy = Proxy.newProxyInstance(luckPermsLoader, new Class<?>[]{calculatorClass},
              new CalculatorHandler());
      Method register = findMethod(contextManager.getClass(), "registerCalculator", calculatorClass);
      if (register == null) {
        throw new NoSuchMethodException("registerCalculator");
      }
      register.invoke(contextManager, calculatorProxy);

      available = true;
      for (Player player : Bukkit.getOnlinePlayers()) {
        applyType(player, VampireEventManager.getPlayerType(player));
      }
    } catch (Throwable throwable) {
      warn("Could not enable the LuckPerms hook; using built-in name styling. " + throwable);
      available = false;
      unregisterCalculator();
    }
  }

  /** Called during plugin shutdown to unregister the context calculator. */
  public static void shutdown() {
    unregisterCalculator();
    configured = false;
    available = false;
  }

  public static boolean isEnabled() {
    return configured && available;
  }

  /** Publishes the player's type to LuckPerms and forces a context recalculation. */
  public static void applyType(Player player, String rawType) {
    if (!isEnabled()) {
      return;
    }
    String type = normalize(rawType);
    try {
      Method getUser = findMethod(userManager.getClass(), "getUser", UUID.class);
      Object user = getUser == null ? null : getUser.invoke(userManager, player.getUniqueId());
      if (user != null) {
        mutateMeta(user, type);
        Object cached = invoke(user, "getCachedData");
        if (cached != null) {
          invoke(cached, "invalidate");
        }
      } else {
        loadAndMutate(player.getUniqueId(), type);
      }
      signal(player);
    } catch (Throwable throwable) {
      warn("Failed to apply LuckPerms type meta: " + throwable);
    }
  }

  /** Removes only the transient meta node that AltarSMP owns. */
  private static void removeType(Player player) {
    if (!available || userManager == null) {
      return;
    }
    try {
      Method getUser = findMethod(userManager.getClass(), "getUser", UUID.class);
      Object user = getUser == null ? null : getUser.invoke(userManager, player.getUniqueId());
      if (user != null) {
        mutateMeta(user, null);
        Object cached = invoke(user, "getCachedData");
        if (cached != null) {
          invoke(cached, "invalidate");
        }
      } else {
        loadAndMutate(player.getUniqueId(), null);
      }
      signal(player);
    } catch (Throwable throwable) {
      warn("Failed to clear LuckPerms type meta: " + throwable);
    }
  }

  /** Fallback for versions where the synchronous user lookup is unavailable. */
  private static void loadAndMutate(UUID uuid, String type) throws Exception {
    Method loadUser = findMethod(userManager.getClass(), "loadUser", UUID.class);
    if (loadUser == null) {
      return;
    }
    Object future = loadUser.invoke(userManager, uuid);
    Object consumer = Proxy.newProxyInstance(LuckPermsHook.class.getClassLoader(),
            new Class<?>[]{Consumer.class}, (proxy, method, args) -> {
              if (method.getName().equals("accept") && args != null && args.length == 1 && args[0] != null) {
                try {
                  mutateMeta(args[0], type);
                } catch (Throwable ignored) {
                  // Never let an async LuckPerms callback propagate into the server.
                }
                return null;
              }
              return proxyDefault(method, proxy, args);
            });
    Method thenAccept = future == null ? null : findMethod(future.getClass(), "thenAccept", Consumer.class);
    if (thenAccept != null) {
      thenAccept.invoke(future, consumer);
    }
  }

  private static Object getUser(UUID uuid) {
    try {
      Method getUser = findMethod(userManager.getClass(), "getUser", UUID.class);
      return getUser == null ? null : getUser.invoke(userManager, uuid);
    } catch (Throwable throwable) {
      return null;
    }
  }

  /** Replaces the transient {@code altarsmp-type} meta node, or just removes it when type is null. */
  private static void mutateMeta(Object user, String type) throws Exception {
    Object data = invoke(user, "transientData");
    if (data == null) {
      return;
    }

    Object predicate = Proxy.newProxyInstance(LuckPermsHook.class.getClassLoader(),
            new Class<?>[]{Predicate.class}, (proxy, method, args) -> {
              if (method.getName().equals("test") && args != null && args.length == 1) {
                return isOurMetaNode(args[0]);
              }
              return proxyDefault(method, proxy, args);
            });
    Method clear = findMethod(data.getClass(), "clear", Predicate.class);
    if (clear != null) {
      clear.invoke(data, predicate);
    }

    if (type == null || metaNodeClass == null) {
      return;
    }
    Object builder = metaNodeClass.getMethod("builder", String.class, String.class)
            .invoke(null, TYPE_KEY, type);
    Object node = builder.getClass().getMethod("build").invoke(builder);
    Method add = findMethod(data.getClass(), "add", nodeClass);
    if (add != null) {
      add.invoke(data, node);
    }
  }

  private static boolean isOurMetaNode(Object node) {
    if (node == null) {
      return false;
    }
    try {
      Method getKey = findMethod(node.getClass(), "getMetaKey");
      return getKey != null && TYPE_KEY.equals(getKey.invoke(node));
    } catch (Throwable throwable) {
      return false;
    }
  }

  private static void signal(Player player) {
    if (contextManager == null) {
      return;
    }
    try {
      Method signal = findMethod(contextManager.getClass(), "signalContextUpdate", Object.class);
      if (signal != null) {
        signal.invoke(contextManager, player);
      }
    } catch (Throwable throwable) {
      warn("Failed to refresh LuckPerms context: " + throwable);
    }
  }

  private static void unregisterCalculator() {
    if (contextManager != null && calculatorProxy != null && calculatorClass != null) {
      try {
        Method unregister = findMethod(contextManager.getClass(), "unregisterCalculator", calculatorClass);
        if (unregister != null) {
          unregister.invoke(contextManager, calculatorProxy);
        }
      } catch (Throwable ignored) {
        // The hook is being torn down; nothing useful can be done here.
      }
    }
  }

  /**
   * Removes only the scoreboard teams and names this plugin created, so switching to LuckPerms
   * does not leave stale red/yellow tablist colors behind.
   */
  private static void clearBukkitOverrides() {
    if (Bukkit.getScoreboardManager() == null) {
      return;
    }
    Scoreboard scoreboard = Bukkit.getScoreboardManager().getMainScoreboard();
    for (Player player : Bukkit.getOnlinePlayers()) {
      Team team = scoreboard.getTeam("dw_" + player.getName());
      if (team == null) {
        continue;
      }
      try {
        team.unregister();
      } catch (Throwable ignored) {
        // Ignore teams owned by another plugin or already removed.
      }
      try {
        player.displayName(null);
        player.playerListName(null);
      } catch (Throwable ignored) {
        // Nothing else to clean up if the platform rejects null names.
      }
    }
  }

  private static String normalize(String rawType) {
    if (rawType == null || rawType.isEmpty()) {
      return "human";
    }
    return rawType.toLowerCase(Locale.ROOT);
  }

  private static Object invoke(Object target, String name) {
    if (target == null) {
      return null;
    }
    try {
      Method method = findMethod(target.getClass(), name);
      return method == null ? null : method.invoke(target);
    } catch (Throwable throwable) {
      return null;
    }
  }

  /** Version-tolerant method lookup: public methods already include interface implementations. */
  private static Method findMethod(Class<?> type, String name, Class<?>... params) {
    for (Method method : type.getMethods()) {
      if (!method.getName().equals(name)) {
        continue;
      }
      Class<?>[] declared = method.getParameterTypes();
      if (declared.length != params.length) {
        continue;
      }
      boolean matches = true;
      for (int i = 0; i < declared.length; i++) {
        if (!declared[i].isAssignableFrom(params[i])) {
          matches = false;
          break;
        }
      }
      if (matches) {
        return method;
      }
    }
    return null;
  }

  private static Object proxyDefault(Method method, Object proxy, Object[] args) {
    // Unknown methods must still return a valid value; returning null for a primitive would
    // throw inside LuckPerms on a newer API version.
    Class<?> returnType = method.getReturnType();
    if (returnType == boolean.class) return false;
    if (returnType == byte.class) return (byte) 0;
    if (returnType == short.class) return (short) 0;
    if (returnType == int.class) return 0;
    if (returnType == long.class) return 0L;
    if (returnType == float.class) return 0F;
    if (returnType == double.class) return 0D;
    if (returnType == char.class) return '\0';
    return switch (method.getName()) {
      case "toString" -> "AltarSMPLuckPermsHook";
      case "hashCode" -> System.identityHashCode(proxy);
      case "equals" -> proxy == args[0];
      default -> null;
    };
  }

  private static void warn(String message) {
    if (warned) {
      return;
    }
    warned = true;
    AltarSMP.getInstance().getLogger().warning("[AltarSMP] " + message);
  }

  /** Implements LuckPerms' ContextCalculator without importing it. */
  private static final class CalculatorHandler implements InvocationHandler {
    @Override
    public Object invoke(Object proxy, Method method, Object[] args) {
      return switch (method.getName()) {
        case "calculate" -> {
          if (args != null && args.length >= 2 && args[1] != null) {
            String type = "human";
            if (args[0] instanceof Player player) {
              type = normalize(VampireEventManager.getPlayerType(player));
            }
            try {
              Method accept = findMethod(args[1].getClass(), "accept", String.class, String.class);
              if (accept != null) {
                accept.invoke(args[1], TYPE_KEY, type);
              }
            } catch (Throwable ignored) {
              // A failed context write must never break a permission lookup.
            }
          }
          yield null;
        }
        case "estimatePotentialContexts" -> emptyContextSet;
        default -> proxyDefault(method, proxy, args);
      };
    }
  }
}
