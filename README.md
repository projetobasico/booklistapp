# BookListApp

A professional Android application demonstrating robust MVVM architecture, RxJava integration, Retrofit for networking, and Hilt for dependency injection.

## 📱 Features

- **Book List Display**: Fetches and displays a list of books from the Open Library API
- **Book Details**: Tap any book to view detailed information in a bottom sheet
- **Offline Caching**: Books are cached locally using Room database for offline access
- **Loading States**: Professional loading indicators while fetching data
- **Error Handling**: User-friendly error messages with retry functionality
- **Modern UI**: Built with Jetpack Compose and Material Design 3

## 🏗️ Architecture

This app follows the **MVVM (Model-View-ViewModel)** architecture pattern with clear separation of concerns:

### Layers

1. **Presentation Layer**
   - `BookListScreen`: Main UI screen with Compose
   - `BookItem`: Reusable book list item component
   - `BookDetailsBottomSheet`: Bottom sheet for book details
   - `BookListViewModel`: Manages UI state and business logic

2. **Domain Layer**
   - `BookListState`: Sealed class representing UI states (Loading, Success, Error)
   - `BookDetailsState`: State for book details bottom sheet

3. **Data Layer**
   - `BookRepository`: Single source of truth for book data
   - `BookDao`: Room database access objects
   - `OpenLibraryApi`: Retrofit API interface
   - `BookDatabase`: Room database configuration

4. **Dependency Injection**
   - `NetworkModule`: Provides Retrofit and API dependencies
   - `DatabaseModule`: Provides Room database dependencies

## 🛠️ Tech Stack

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose
- **Architecture**: MVVM
- **Dependency Injection**: Hilt
- **Reactive Programming**: RxJava 3
- **Networking**: Retrofit + OkHttp + Gson
- **Local Database**: Room
- **Image Loading**: Coil
- **Async Operations**: RxJava + Coroutines

## 🔧 Dependencies

### Core Libraries
- `dagger-hilt-android`: Dependency injection
- `compose-bom`: Jetpack Compose BOM
- `coil-compose`: Image loading
- `lifecycle-viewmodel-compose`: ViewModel integration

### Networking
- `retrofit`: HTTP client
- `retrofit-converter-gson`: JSON parsing
- `retrofit-adapter-rxjava3`: RxJava integration
- `okhttp`: HTTP client
- `okhttp-logging-interceptor`: Request logging

### Reactive
- `rxjava3`: Reactive programming
- `rxandroid3`: Android-specific RxJava

### Database
- `room-runtime`: Local database
- `room-ktx`: Room Kotlin extensions
- `room-compiler`: Room annotation processor

## 📋 Requirements

- **Minimum SDK**: 26 (Android 8.0)
- **Target SDK**: 36
- **Kotlin Version**: 2.0.21
- **Gradle Version**: 8.13.0

## 🚀 Getting Started

### Prerequisites

1. Android Studio Hedgehog or later
2. JDK 11 or later
3. Android SDK with minimum API 26

### Setup Instructions

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd BookListApp
   ```

2. **Open in Android Studio**
   - File → Open → Select the project folder

3. **Sync Gradle**
   - Android Studio will automatically sync Gradle
   - Wait for all dependencies to download

4. **Run the app**
   - Click Run (▶️) or press Shift+F10
   - Select an emulator or connected device
   - The app will build and launch

## 🎯 API Used

This app uses the [Open Library API](https://openlibrary.org/developers/api) to fetch book data.

**Endpoint**: `https://openlibrary.org/people/mekBot/books/want-to-read.json`

The API provides:
- Book covers
- Title and author information
- Publication years
- Reading log data

This endpoint works for users with public reading logs. The app fetches data from the authenticated or public user's want-to-read list.

## 📂 Project Structure

```
app/
├── src/
│   ├── main/
│   │   ├── java/com/example/booklistapp/
│   │   │   ├── BookListApplication.kt          # Hilt application
│   │   │   ├── MainActivity.kt                 # Entry point
│   │   │   ├── data/
│   │   │   │   ├── local/
│   │   │   │   │   ├── BookDao.kt              # Room DAO
│   │   │   │   │   └── BookDatabase.kt         # Database config
│   │   │   │   ├── model/
│   │   │   │   │   └── Book.kt                 # Entity model
│   │   │   │   ├── network/
│   │   │   │   │   ├── OpenLibraryApi.kt       # Retrofit interface
│   │   │   │   │   └── model/
│   │   │   │   │       └── ApiModels.kt        # API models
│   │   │   │   └── repository/
│   │   │   │       └── BookRepository.kt       # Data repository
│   │   │   ├── di/
│   │   │   │   ├── NetworkModule.kt            # Network DI
│   │   │   │   └── DatabaseModule.kt           # Database DI
│   │   │   ├── ui/
│   │   │   │   ├── components/
│   │   │   │   │   ├── BookItem.kt             # Book item UI
│   │   │   │   │   └── BookDetailsBottomSheet.kt
│   │   │   │   ├── screens/
│   │   │   │   │   └── BookListScreen.kt       # Main screen
│   │   │   │   ├── state/
│   │   │   │   │   └── BookListState.kt        # UI states
│   │   │   │   ├── theme/                      # Theme files
│   │   │   │   └── viewmodel/
│   │   │   │       └── BookListViewModel.kt    # ViewModel
│   │   │   └── AndroidManifest.xml
│   │   └── res/                                # Resources
│   └── test/                                   # Unit tests
├── build.gradle.kts                            # App build config
├── proguard-rules.pro                          # ProGuard rules
gradle/
└── libs.versions.toml                          # Dependency versions
build.gradle.kts                                # Root build config
settings.gradle.kts                             # Project settings
```

## 🎨 UI/UX Features

- **Material Design 3**: Modern, beautiful UI following Google's latest design guidelines
- **Dynamic Colors**: Adapts to system theme and dynamic colors on Android 12+
- **Loading States**: Circular progress indicator during data fetch
- **Error Handling**: Clear error messages with retry button
- **Empty States**: Friendly message when no books are available
- **Book Covers**: Beautiful book cover images loaded asynchronously
- **Bottom Sheet**: Smooth animations for book details

## 🔒 Error Handling

The app implements comprehensive error handling:

1. **Network Errors**: Shows user-friendly messages when API calls fail
2. **Data Errors**: Handles malformed responses gracefully
3. **Cache Errors**: Falls back to cached data when available
4. **Offline Support**: Works offline using cached data from Room

## 🧪 Testing

**Comprehensive RxJava implementation with 24 unit tests throughout all layers!**

### RxJava Implementation Overview

RxJava is used **throughout the entire application stack**:
- ✅ **API Layer** - Retrofit returns `Single<BooksResponse>`
- ✅ **Repository Layer** - RxJava methods (`Single`, `Flowable`, `Maybe`, `Completable`)
- ✅ **ViewModel Layer** - RxJava reactive streams with operators
- ✅ **Subscription Management** - `CompositeDisposable` for lifecycle

### RxJava Operators Used

**Transformation**: `map`, `flatMap`, `filter`
**Chaining**: `andThen` (Completable → Single)
**Side Effects**: `doOnSubscribe`, `doOnSuccess`, `doOnError`, `doOnComplete`
**Threading**: `subscribeOn(Schedulers.io())`, `observeOn(AndroidSchedulers.mainThread())`

### Test Coverage

- **Repository Layer** - 12 tests covering:
  - RxJava reactive stream operations
  - Error handling with RxJava
  - Operator chaining (map, flatMap, andThen)
  - Scheduler verification
  - All reactive types (Single, Flowable, Maybe, Completable)

- **ViewModel Layer** - 12 tests covering:
  - RxJava Flowable for database observation
  - RxJava Single for API operations
  - RxJava operators (map, filter, doOnSubscribe, doOnSuccess, doOnError)
  - RxJava Completable with andThen chaining
  - CompositeDisposable subscription management
  - Scheduler usage verification

### Running Tests
```bash
# Run all tests
./gradlew test

# Run Repository tests
./gradlew test --tests "com.example.booklistapp.data.repository.BookRepositoryTest"

# Run ViewModel tests
./gradlew test --tests "com.example.booklistapp.ui.viewmodel.BookListViewModelTest"
```

## 📝 Code Quality

- **Clean Architecture**: Clear separation of concerns
- **SOLID Principles**: Single responsibility, dependency inversion
- **RxJava Best Practices**: Proper subscription management
- **Kotlin Idioms**: Leverages Kotlin features effectively
- **Material Design**: Follows Material Design guidelines
- **Error Handling**: Comprehensive error states
- **Documentation**: Clear, concise code comments

## 🤝 Contributing

This is a code challenge project demonstrating professional Android development practices.

## 📄 License

This project is created as a code challenge demonstration.

## 👤 Author

Created as part of an Android development code challenge.

## 📚 Additional Notes

- The app demonstrates professional error handling with user-friendly messages
- Offline-first approach ensures good user experience
- Reactive programming with RxJava ensures responsive UI
- Hilt dependency injection makes the codebase testable and maintainable
- Material Design 3 ensures a modern, accessible user interface

