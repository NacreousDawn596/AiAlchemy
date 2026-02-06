# 🧪✨ AI Alchemy — Minecraft AI Crafting Mod

Turn your dropped items into chaotic genius.

**AI Alchemy** is a Fabric mod that lets Minecraft items *discover new crafting results on the fly* using a local AI model (via Ollama). Drop two items near each other → the AI decides what they should become → result is cached forever. Every world becomes its own evolving tech tree.

Yes, it’s basically Infinite Craft but inside Minecraft. Yes, it gets weird. That’s the point.

---

## 🔥 Features

- 🤖 AI-powered item combinations
- 🧠 Local model via Ollama (no cloud needed)
- 💾 Deterministic cache — same combo always = same result
- ⚡ Async requests — no server freezes
- 📦 Works with all registered items
- 🌍 Emergent progression per world
- 🧵 Thread-safe + performance-aware scanning
- 🎯 Drop-based crafting — no GUI needed

---

## 🧪 How It Works

1. Drop two items close together
2. Mod detects the pair
3. Cache checked first
4. If new combo → ask AI model
5. AI returns one valid Minecraft item id
6. Result is validated + spawned
7. Recipe saved to cache
8. Combo is now permanent

Example:

```

wooden pickaxe + diamond → diamond_pickaxe
iron_ingot + iron_ingot → iron_block
bread + fire_charge → ??? (you tell me)

```

Discovery is half the fun.

---

## 🧰 Requirements

- Minecraft ~1.21 (Fabric)
- Fabric Loader (>=0.16.0)
- Fabric API
- Java 17+
- Ollama installed locally (with llama3.2:3b installed too)

---

## ⚙️ Installation

### 1️⃣ Install Fabric

Use the Fabric installer and create a Fabric profile for your Minecraft version.

---

### 2️⃣ Install Fabric API

Put Fabric API into:

```

.minecraft/mods/

```

---

### 3️⃣ Install This Mod

Build or download the jar and drop it into:

```

.minecraft/mods/

````

---

### 4️⃣ Install Ollama

Install Ollama, then pull a model:

```bash
ollama pull llama3.2:3b
ollama serve
````

Keep Ollama running while playing.

---

## 🏗️ Building From Source

```bash
gradlew build
```

Jar output:

```
build/libs/
```

Dev client:

```bash
gradlew runClient
```

---

## 🧠 AI Prompt Rules

The model is instructed to:

* return **exactly one** Minecraft item id
* no explanation
* no extra text
* logical but creative result
* must match registry

Invalid outputs fall back safely.

No hallucinated laser swords. Mostly.

---

## 💾 Cache System

All discovered combinations are stored in:

```
config/aialchemy_cache.json
```

* order independent keys
* auto-saved in batches
* world evolves over time
* delete file to reset discoveries

---

## ⚡ Performance Notes

* Async AI calls (non-blocking)
* Player-area scanning
* Chunk-limited queries
* Pair cooldowns
* Job queue spawn system
* Batched disk writes

Translation: your TPS stays alive.

---

## 🎮 Gameplay Tips

* Try weird combos
* Try tool + material
* Try food + fire
* Try mob drops together
* Try things that feel illegal

Some results are genius.
Some results are cursed.
Both are correct.

---

## 🛠️ Config Ideas (Easy to Add)

* combo blacklist
* tier limits
* rarity weighting
* per-player discoveries
* JEI integration
* recipe book export

---

## ⚠️ Known Chaos

* AI can be too creative
* progression can break balance
* speedrunners will cry
* you will laugh

---

## 📜 License

MIT — go wild, just don’t pretend you invented alchemy.

---

## 🚀 Roadmap

* discovery trees
* combo visualization
* biome-influenced crafting
* “cursed mode”

---

## 🧪 Final Words

If regular crafting feels too predictable…

Drop items.
Trust the AI.
Accept the consequences.

Happy crafting, wizard.