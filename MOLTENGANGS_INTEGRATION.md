# MoltenGangs Integration - ZenUtils

## 🎯 Objectif
Empêcher les messages de gang chat d'être envoyés dans le chat général quand un joueur utilise `/gang chat`.

## 🔧 Fonctionnement

### 1. **Détection MoltenGangs**
```java
// Hook automatique via reflection
MoltenGangsHook hook = new MoltenGangsHook(plugin);
```

### 2. **Vérification Gang Chat**
```java
// Vérifie si le joueur est en mode gang chat
boolean inGangChat = hook.isPlayerInGangChat(player);
```

### 3. **Filtrage des Messages**
```java
// Si gang chat détecté → Ignore le message dans le chat général
if (hook.isPlayerInGangChat(player)) {
    return true; // Ignore le message
}
```

## 📋 Configuration

```yaml
chat:
  molten-gangs:
    enabled: true      # Active/désactive l'intégration
    debug: false       # Logs détaillés pour debug
```

## 🚀 Ordre d'exécution

1. **Joueur envoie un message** → `/gang chat`
2. **MoltenGangs Hook** → Détecte le mode gang chat
3. **ZenUtils** → Ignore le message (pas de traitement)
4. **MoltenGangs** → Gère le message dans le chat de gang
5. **Résultat** → Message uniquement dans le chat de gang ✅

## 🛠️ Debug

```bash
/zenutils debug-chat
```

Affiche :
- ✅ **MoltenGangs Plugin**: true/false
- ✅ **MoltenGangs Hook Status**: Enabled/Disabled + détails

## 🔍 Logs de Debug

```yaml
chat:
  molten-gangs:
    debug: true  # Active les logs détaillés
```

Logs affichés :
- `MoltenGangs Hook: Enabled`
- `MoltenGangs Hook: Successfully initialized`
- `MoltenGangs Hook: Player [Nom] is in gang chat mode`
- `ChatListener: Ignoring gang chat message from [Nom]`

## ✅ Avantages

- 🎯 **Zero conflit** avec MoltenGangs
- 🚫 **Pas de double envoi** (gang + général)
- 🔧 **Configuration flexible** (enable/disable)
- 🐛 **Debug complet** pour diagnostiquer
- ⚡ **Performance optimisée** (reflection lazy)

## 🔧 API MoltenGangs Utilisée

```java
// Classes MoltenGangs utilisées via reflection
com.molten.gangs.MoltenGangs.getInstance()
com.molten.gangs.storage.GangStorage.getGangByPlayer(UUID)
com.molten.gangs.storage.GangStorage.inGangChat(UUID)
```

## 🎯 Résultat Final

**Avant** : Message envoyé dans gang chat + chat général ❌
**Après** : Message envoyé uniquement dans gang chat ✅ 