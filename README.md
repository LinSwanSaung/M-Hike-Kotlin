# M-Hike – Native Android Companion

This root README documents the **Kotlin / Jetpack Compose** implementation.  
The cross-platform React Native build now lives in `react-native/` with its own `README.md`.

## 🏗️ Architecture

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose with stable Material Design
- **Database**: Room (SQLite) with MVVM architecture
- **Minimum SDK**: 23, Target SDK: 33

## 🚀 Features

### Core Features ✅
- [x] **Hike Entry Form** - Add/edit hikes with validation and confirmation
- [x] **Database Storage** - Store and manage hikes with Room database
- [x] **Search & Filters** - Live search with debounced input (300ms) and advanced filtering
- [x] **Observations** - Add multiple observations per hike
- [x] **Photo Capture** - Camera integration with proper permissions
- [x] **Responsive UI** - Adaptive layout for phones and tablets

### Modern UI/UX ✅
- [x] **Design System** - Complete component library with design tokens
- [x] **Animations** - Smooth transitions and item placement animations
- [x] **Accessibility** - WCAG compliant with proper semantics
- [x] **Loading States** - Skeleton loading with shimmer effects
- [x] **Error Handling** - Comprehensive error states and user feedback

## 📱 Screens

1. **Main Screen** - Search, filter, and browse hikes
2. **Add/Edit Hike** - Form with validation and photo capture
3. **Hike Details** - View full hike information and observations
4. **UI Showcase** - Component library preview

## 🗄️ Database Schema

### Hikes Table
```sql
CREATE TABLE hikes (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    location TEXT NOT NULL,
    date_iso TEXT NOT NULL,
    parking INTEGER NOT NULL,
    length_km REAL NOT NULL,
    difficulty TEXT NOT NULL,
    description TEXT,
    terrain_type TEXT,
    estimated_duration TEXT,
    photo_uri TEXT
);
```

### Observations Table
```sql
CREATE TABLE observations (
    id TEXT PRIMARY KEY,
    hike_id TEXT NOT NULL,
    text TEXT NOT NULL,
    timestamp_iso TEXT NOT NULL,
    comments TEXT,
    FOREIGN KEY (hike_id) REFERENCES hikes (id) ON DELETE CASCADE
);
```

## 🛠️ Build Instructions

### Prerequisites
- Android Studio Hedgehog or later
- Android SDK 23+ 
- Kotlin 1.9.10+

### Setup
1. Clone the repo and open it in Android Studio Hedgehog+
2. Use the `app` module run configuration (targets `MainActivity`)
3. Let Gradle sync, then press **Run** to deploy to an emulator/device

### Gradle Commands
```bash
# From repo root
./gradlew assembleDebug   # Build the Android APK
./gradlew test            # Execute JVM unit tests
```

## 🧪 Testing

### Unit Tests
- **HikeDaoTest** - Room database operations (8 tests)
- **MainViewModelTest** - Search debouncing and state management (8 tests)

### Run Tests
```bash
./gradlew test
```

## 📦 Libraries Used

### Core
- `androidx.compose:compose-bom:2023.09.02`
- `androidx.compose.material:material` (stable Material Design)
- `androidx.navigation:navigation-compose:2.7.4`
- `androidx.room:room-runtime:2.5.0`

### Image & UI
- `io.coil-kt:coil-compose:2.5.0` - Image loading
- `com.google.accompanist:accompanist-placeholder-material:0.32.0` - Shimmer loading

### Testing
- `androidx.room:room-testing` - In-memory database testing
- `kotlinx-coroutines-test` - Coroutine testing utilities

## 🎨 Design System

### Colors
- **Primary**: Forest Green (#2E7D32)
- **Secondary**: Earth Brown (#5D4037)
- **Accent**: Trail Orange (#FF6F00)

### Components
- `SearchBar` - Debounced search with accessibility
- `HikeCard` - Responsive hike display with image support
- `FilterChip` - Custom filter selection
- `PrimaryButton` - Loading states and animations
- `ConfirmationDialog` - User action confirmation

## 📁 Project Structure

```
app/
├── src/main/
│   ├── java/com/comp1786/mhike/
│   │   ├── data/        # Room entities, DAOs, repositories
│   │   ├── ui/          # Compose screens, components, navigation, theme
│   │   └── utils/       # Helpers for permissions, routing, etc.
│   └── res/             # Compose-friendly colors, strings, drawables
├── src/test/            # JVM unit tests
└── build.gradle         # Module gradle script

schema/                  # SQL schema shared with coursework write-up
```

## 🔧 Development Notes

### Key Implementation Details
- **Search Debouncing**: 300ms delay using StateFlow.debounce()
- **MVVM Pattern**: Repository + ViewModel + Compose UI
- **State Management**: StateFlow with collectAsStateWithLifecycle()
- **Responsive Layout**: Adaptive grid for tablets (>600dp width)
- **Photo Handling**: FileProvider with proper URI management
- **Validation**: Inline form validation with user-friendly messages

### Performance Optimizations
- Efficient filtering for large datasets
- LazyColumn/Grid with proper keys
- Compose recomposition optimization
- In-memory database for testing

## 📝 Sample Data

The app includes 3 sample hikes in `assets/sample_import.json`:
1. Sunset Ridge Trail (Medium, 8.5km)
2. Waterfall Creek Walk (Easy, 4.2km) 
3. Mount Challenge Summit (Hard, 12.3km)

## ✅ Completed Features

All core features have been implemented and tested:
- ✅ Complete AddEditHikeScreen with validation and confirmation dialogs
- ✅ Complete HikeDetailScreen with full functionality
- ✅ Advanced search and filtering system
- ✅ Photo capture and gallery integration
- ✅ Data import/export via deep links

## 📄 License

This project is created for COMP1786 coursework purposes.
