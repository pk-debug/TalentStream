import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

/// Starts the Flutter job analytics experience.
void main() => runApp(const JobAnalyticsApp());

/// Root widget that supplies the app theme and opens the analytics dashboard.
class JobAnalyticsApp extends StatelessWidget {
  /// Creates the root analytics app widget.
  const JobAnalyticsApp({super.key});

  /// Builds the Material app and chooses [AnalyticsDashboard] as its home.
  ///
  /// The app uses Material 3 components and a purple seed color for its theme.
  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        useMaterial3: true,
        colorSchemeSeed: Colors.deepPurple,
      ),
      home: const AnalyticsDashboard(),
    );
  }
}

/// Displays job-market summary values received from the native Android app.
class AnalyticsDashboard extends StatefulWidget {
  /// Creates the stateful analytics dashboard.
  const AnalyticsDashboard({super.key});

  /// Creates the state object that loads and stores the dashboard values.
  @override
  State<AnalyticsDashboard> createState() => _AnalyticsDashboardState();
}

/// Owns the analytics values and communicates with Android through a method
/// channel.
class _AnalyticsDashboardState extends State<AnalyticsDashboard> {
  static const platform = MethodChannel('com.pawan.hirejetpack/analytics');
  
  String _jobCount = "0";
  String _topCategory = "Loading...";

  /// Starts loading native analytics after the dashboard state is created.
  @override
  void initState() {
    super.initState();
    _fetchNativeData();
  }

  /// Loads job counts and category information from the Android host app.
  ///
  /// If the native method call fails, the dashboard displays the error message
  /// in place of the top category.
  Future<void> _fetchNativeData() async {
    try {
      final Map<dynamic, dynamic> result = await platform.invokeMethod('getAnalyticsData');
      setState(() {
        _jobCount = result['jobCount']?.toString() ?? "0";
        _topCategory = result['topCategory'] ?? "None";
      });
    } on PlatformException catch (e) {
      setState(() {
        _topCategory = "Failed to load data: '${e.message}'.";
      });
    }
  }

  /// Builds the dashboard using the latest values loaded from Android.
  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Job Market Analytics', style: TextStyle(fontWeight: FontWeight.bold)),
        backgroundColor: Theme.of(context).colorScheme.inversePrimary,
      ),
      body: Padding(
        padding: const EdgeInsets.all(24.0),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text(
              "Market Overview",
              style: TextStyle(fontSize: 24, fontWeight: FontWeight.bold),
            ),
            const SizedBox(height: 24),
            _buildStatCard(
              "Total Active Jobs",
              _jobCount,
              Icons.work,
              Colors.blue,
            ),
            const SizedBox(height: 16),
            _buildStatCard(
              "Top Trending Category",
              _topCategory,
              Icons.trending_up,
              Colors.green,
            ),
            const SizedBox(height: 32),
            const Text(
              "Hiring Trends",
              style: TextStyle(fontSize: 20, fontWeight: FontWeight.bold),
            ),
            const SizedBox(height: 16),
            Expanded(
              child: Container(
                decoration: BoxDecoration(
                  color: Colors.grey[100],
                  borderRadius: BorderRadius.circular(16),
                ),
                child: const Center(
                  child: Text("Interactive Chart Placeholder"),
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }

  /// Builds one summary card with a label, value, icon, and accent color.
  ///
  /// [title] describes the statistic, [value] is the displayed result,
  /// [icon] identifies the statistic visually, and [color] sets its accent.
  Widget _buildStatCard(String title, String value, IconData icon, Color color) {
    return Card(
      elevation: 0,
      color: color.withOpacity(0.1),
      shape: RoundedCornerShape(16),
      child: Padding(
        padding: const EdgeInsets.all(20.0),
        child: Row(
          children: [
            Icon(icon, size: 40, color: color),
            const SizedBox(width: 20),
            Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(title, style: const TextStyle(fontSize: 14, color: Colors.black54)),
                Text(value, style: TextStyle(fontSize: 22, fontWeight: FontWeight.bold, color: color)),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

/// A rounded rectangle shape that accepts a radius like Android's
/// `RoundedCornerShape`.
class RoundedCornerShape extends RoundedRectangleBorder {
  /// Creates a rounded rectangle whose corners use [radius].
  RoundedCornerShape(double radius) : super(borderRadius: BorderRadius.circular(radius));
}
