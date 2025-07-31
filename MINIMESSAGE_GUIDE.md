# MiniMessage Integration Guide - ZenUtils

ZenUtils now supports **MiniMessage** for beautiful, smooth gradients and advanced text formatting! This is a major upgrade from the old gradient system.

## What's New?

✅ **Superior Gradients**: Much smoother and more beautiful than legacy system  
✅ **Rainbow Effects**: Built-in rainbow animations  
✅ **Advanced Colors**: Support for all color formats  
✅ **Modern Syntax**: Easy-to-use MiniMessage tags  
✅ **Backward Compatibility**: Old configurations still work  

## Getting Started

### 1. Basic MiniMessage Syntax

```yaml
# In your chatcolor.yml - gradients section
gradients:
  my_gradient:
    # Option 1: Legacy (still works)
    colors: ["#FF0000", "#00FF00", "#0000FF"]
    
    # Option 2: MiniMessage (recommended!)
    minimessage: "<gradient:red:green:blue>TEXT_PLACEHOLDER</gradient>"
    
    material: DIAMOND
    name: "<gradient:red:green:blue><bold>My Gradient</bold></gradient>"
    # ... rest of config
```

### 2. Color Formats

MiniMessage supports multiple color formats:

```yaml
# Named colors
minimessage: "<gradient:red:blue>text</gradient>"

# Hex colors
minimessage: "<gradient:#ff0000:#0000ff>text</gradient>"

# Mixed formats
minimessage: "<gradient:gold:#ff6600:yellow>text</gradient>"
```

### 3. Special Effects

```yaml
# Rainbow effect (automatic color cycling)
minimessage: "<rainbow>text</rainbow>"

# Gradient with formatting
minimessage: "<gradient:red:blue><bold><italic>text</italic></bold></gradient>"

# Single color with formatting
minimessage: "<color:#ff0000><bold>red text</bold></color>"
```

## Example Configurations

### Fire Gradient
```yaml
fire:
  minimessage: "<gradient:red:orange:yellow><bold>FIRE</bold></gradient>"
  material: BLAZE_POWDER
  name: "<gradient:red:orange:yellow><bold>FIRE</bold></gradient>"
  slot: 20
  lore:
    - "&7Beautiful fire gradient"
    - "&7Syntax: <gradient:red:orange:yellow>text</gradient>"
    - ""
    - "&7Click to select!"
  permission: "zenutils.chatcolor.gradient"
```

### Ocean Gradient
```yaml
ocean:
  minimessage: "<gradient:#000080:#0066CC:#00CCFF><bold>OCEAN</bold></gradient>"
  material: PRISMARINE_SHARD
  name: "<gradient:#000080:#0066CC:#00CCFF><bold>OCEAN</bold></gradient>"
  # ... rest of config
```

### Rainbow Effect
```yaml
rainbow:
  minimessage: "<rainbow><bold>RAINBOW</bold></rainbow>"
  material: PRISMARINE_CRYSTALS
  name: "<rainbow><bold>RAINBOW</bold></rainbow>"
  # ... rest of config
```

### Cyberpunk Style
```yaml
cyberpunk:
  minimessage: "<gradient:#ff00ff:#00ffff:#ff0080><bold>CYBERPUNK</bold></gradient>"
  material: END_CRYSTAL
  name: "<gradient:#ff00ff:#00ffff:#ff0080><bold>CYBERPUNK</bold></gradient>"
  # ... rest of config
```

## Available Commands

- `/zenutils gradients` - Show MiniMessage examples with live previews
- `/zenutils reload` - Reload config after making changes
- `/chatcolor` - Open the color selection GUI

## MiniMessage Syntax Reference

### Colors
- `<red>`, `<blue>`, `<green>`, `<yellow>`, `<purple>`, etc.
- `<#ff0000>` (hex colors)
- `<color:red>text</color>`

### Gradients
- `<gradient:color1:color2>text</gradient>`
- `<gradient:#ff0000:#00ff00>text</gradient>`
- `<gradient:red:orange:yellow>text</gradient>`

### Special Effects
- `<rainbow>text</rainbow>` - Automatic rainbow cycling
- `<bold>text</bold>` - Bold text
- `<italic>text</italic>` - Italic text
- `<underlined>text</underlined>` - Underlined text
- `<strikethrough>text</strikethrough>` - Strikethrough text
- `<obfuscated>text</obfuscated>` - Obfuscated/magic text

### Combined Effects
```yaml
# Gradient + Bold + Italic
minimessage: "<gradient:red:blue><bold><italic>Amazing Text</italic></bold></gradient>"

# Rainbow + Bold
minimessage: "<rainbow><bold>Rainbow Bold Text</bold></rainbow>"
```

## Migration from Legacy

If you have existing gradients, you don't need to change anything! The system will automatically use the legacy `colors` list if no `minimessage` is specified.

To upgrade to MiniMessage:

1. Add a `minimessage` field to your gradient
2. Use MiniMessage syntax instead of color lists
3. Test with `/zenutils gradients` command
4. Reload with `/zenutils reload`

## Troubleshooting

### Gradient not showing?
- Check syntax: `<gradient:color1:color2>text</gradient>`
- Ensure colors are valid (red, blue, #ff0000, etc.)
- Use `/zenutils gradients` to test examples

### Legacy colors still used?
- Make sure you have the `minimessage` field in your config
- MiniMessage takes priority over `colors` list
- Reload config with `/zenutils reload`

### Need help?
- Use `/zenutils gradients` for live examples
- Check console for any error messages
- Verify your YAML syntax is correct

## Performance Notes

MiniMessage gradients are:
- ✅ **Faster** than legacy gradients
- ✅ **Smoother** color transitions
- ✅ **More memory efficient**
- ✅ **Fully compatible** with all Spigot/Paper versions

Enjoy your beautiful new gradients! 🌈 