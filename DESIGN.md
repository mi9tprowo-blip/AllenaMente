# AllenaMente — Design System (Expressive Bento)

Linguaggio visivo condiviso tra **Oggi**, **Allenati** e **Progressi**, implementato in [BentoTokens.kt](app/src/main/java/com/example/ui/theme/BentoTokens.kt), [Theme.kt](app/src/main/java/com/example/ui/theme/Theme.kt) e [ExpressiveLayout.kt](app/src/main/java/com/example/ui/components/ExpressiveLayout.kt).

## Colori dei 4 pilastri cognitivi
Definiti in `Color.kt` (`LightPillarColors` / `DarkPillarColors`) e sempre abbinati a `onAccent(accent)` per garantire contrasto leggibile su riempimenti pieni:

| Pilastro | Light | Dark | Forma M3E |
|---|---|---|---|
| **Logica** | `#B45309` (Ambra) | `#FBBF24` | `Cookie4Sided` |
| **Memoria** | `#0F766E` (Teal) | `#2DD4BF` | `Flower` / `Clover4Leaf` |
| **Riflessi** | `#BE123C` (Rosa) | `#FB7185` | `SoftBurst` |
| **Empatia** | `#4338CA` (Indaco) | `#818CF8` | `Heart` |

> **Regola Material You & Dark Mode**: usare sempre `MaterialTheme.colorScheme.*` per superfici neutre/testi e `BentoTokens.tileFill(accent, isDark)` / `onAccent(accent)` per gli accenti, evitando colori di testo hardcoded.

## Token geometrici, ombre e spaziatura
- **Raggio tile Bento**: `26.dp` (`BentoTokens.TileCornerRadius`)
- **Raggio hero card**: `28.dp` (`BentoTokens.HeroCornerRadius`)
- **Raggio stat tile**: `22.dp` (`BentoTokens.StatCornerRadius`)
- **Spaziatura griglia Bento**: `12.dp` (`BentoTokens.GridSpacing`)
- **Bordo tile**: `1.2.dp` (`0.24f` inattivo / `0.55f` attivo)
- **Bottom bar flottante**: `shadowElevation = 10.dp`, `tonalElevation = 6.dp`
- **Safe `contentPadding` inferiore**:
  - Tab principali (`MainTabScaffold`): `36.dp` oltre `innerPadding` della `Scaffold`
  - Sottoschermate (`SubScreenScaffold`): `40.dp`

## Motion & accessibilità
- **Press-scale su GPU (`graphicsLayer`)**: `0.96f` per tile Bento, `0.98f` per righe `GroupedListItem`, guidato da `MaterialTheme.motionScheme.fastSpatialSpec()`.
- **Rispetto di `LocalReduceMotion`**: disattiva press-scale e animazioni decorative quando l'utente abilita *Rimuovi animazioni*.
- **Touch target & TalkBack**: minimo `48.dp` sulle azioni interattive; `importantForAccessibility` / `semantics` espliciti su elementi decorativi e switch.
