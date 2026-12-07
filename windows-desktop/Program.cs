using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.Net.Http;
using System.Reflection;
using System.Text;
using System.Text.Json;
using System.Threading.Tasks;
using System.Windows.Forms;

namespace JarvisDesktop
{
    internal static class Program
    {
        [STAThread]
        static void Main()
        {
            Application.SetHighDpiMode(HighDpiMode.PerMonitorV2);
            Application.EnableVisualStyles();
            Application.SetCompatibleTextRenderingDefault(false);
            Application.Run(new JarvisMainForm());
        }
    }

    public class DesktopSettings
    {
        public string ApiKey { get; set; } = "";
        public string Model { get; set; } = "gemini-2.5-flash";
        public string Persona { get; set; } = "JARVIS";
        public string GithubRepo { get; set; } = "pawatps080/jarvis-mark-lxxxv";
        public string SmartHomeUrl { get; set; } = "http://homeassistant.local:8123";
        public string SmartHomeToken { get; set; } = "";
        public bool VoiceMuted { get; set; } = false;
    }

    public class JarvisMainForm : Form
    {
        // Stark Mark LXXXV Palette
        private static readonly Color BgDark = Color.FromArgb(5, 11, 20);
        private static readonly Color BgPanel = Color.FromArgb(10, 22, 38);
        private static readonly Color BgSurface = Color.FromArgb(14, 30, 50);
        private static readonly Color CyanAccent = Color.FromArgb(0, 229, 255);
        private static readonly Color CyanLight = Color.FromArgb(128, 243, 255);
        private static readonly Color GoldAccent = Color.FromArgb(255, 215, 0);
        private static readonly Color GreenAccent = Color.FromArgb(0, 230, 118);
        private static readonly Color RedAccent = Color.FromArgb(255, 69, 58);
        private static readonly Color TextPrimary = Color.FromArgb(232, 244, 255);
        private static readonly Color TextMuted = Color.FromArgb(138, 166, 194);

        private readonly HttpClient _http = new HttpClient { Timeout = TimeSpan.FromSeconds(30) };
        private readonly string _settingsPath;
        private DesktopSettings _settings;
        private object? _sapiVoice;
        private Type? _sapiType;
        private bool _isBusy = false;

        // UI Controls
        private RichTextBox _chatLog = null!;
        private TextBox _promptBox = null!;
        private Button _sendBtn = null!;
        private Button _muteBtn = null!;
        private TextBox _apiKeyBox = null!;
        private ComboBox _modelBox = null!;
        private ComboBox _personaBox = null!;
        private TextBox _repoBox = null!;
        private TextBox _haUrlBox = null!;
        private TextBox _haTokenBox = null!;
        private Label _statusLabel = null!;
        private Label _arcTelemetryLabel = null!;
        private System.Windows.Forms.Timer _telemetryTimer = null!;
        private readonly Random _rng = new Random();

        public JarvisMainForm()
        {
            AutoScaleMode = AutoScaleMode.Dpi;
            DoubleBuffered = true;

            string appDir = Path.Combine(
                Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),
                "JarvisMarkLXXXV"
            );
            Directory.CreateDirectory(appDir);
            _settingsPath = Path.Combine(appDir, "settings.json");
            _settings = LoadSettings();

            InitVoice();
            BuildHudInterface();
            StartTelemetryTimer();

            string activeName = GetPersonaDisplayName();
            AppendChat(activeName, "Good day, sir. Windows Mark LXXXV command console online. Type 'help' for local commands or enter an AI query.", CyanLight);
            Speak($"Good day, sir. {activeName} Windows command console is online.");
        }

        private DesktopSettings LoadSettings()
        {
            try
            {
                if (File.Exists(_settingsPath))
                {
                    string json = File.ReadAllText(_settingsPath);
                    return JsonSerializer.Deserialize<DesktopSettings>(json) ?? new DesktopSettings();
                }
            }
            catch { }
            return new DesktopSettings();
        }

        private void SaveSettings()
        {
            try
            {
                string json = JsonSerializer.Serialize(_settings, new JsonSerializerOptions { WriteIndented = true });
                File.WriteAllText(_settingsPath, json);
            }
            catch { }
        }

        private void InitVoice()
        {
            try
            {
                _sapiType = Type.GetTypeFromProgID("SAPI.SpVoice");
                if (_sapiType != null)
                {
                    _sapiVoice = Activator.CreateInstance(_sapiType);
                    if (_sapiVoice != null)
                    {
                        _sapiType.InvokeMember("Volume", BindingFlags.SetProperty, null, _sapiVoice, new object[] { 100 });
                        ApplyVoicePersona();
                    }
                }
            }
            catch { _sapiVoice = null; }
        }

        private void ApplyVoicePersona()
        {
            if (_sapiType == null || _sapiVoice == null) return;
            try
            {
                string persona = (_settings.Persona ?? "JARVIS").Trim().ToUpperInvariant();
                int rate = persona switch
                {
                    "FRIDAY" => 1,
                    "ULTRON" => -2,
                    _ => 0
                };
                _sapiType.InvokeMember("Rate", BindingFlags.SetProperty, null, _sapiVoice, new object[] { rate });

                object? voices = _sapiType.InvokeMember("GetVoices", BindingFlags.InvokeMethod, null, _sapiVoice, null);
                if (voices == null) return;
                int count = Convert.ToInt32(voices.GetType().InvokeMember("Count", BindingFlags.GetProperty, null, voices, null));
                for (int i = 0; i < count; i++)
                {
                    object? token = voices.GetType().InvokeMember("Item", BindingFlags.InvokeMethod, null, voices, new object[] { i });
                    if (token == null) continue;
                    string desc = token.GetType().InvokeMember("GetDescription", BindingFlags.InvokeMethod, null, token, null)?.ToString() ?? "";
                    bool match = persona == "FRIDAY"
                        ? (desc.Contains("Hazel", StringComparison.OrdinalIgnoreCase) ||
                           desc.Contains("Zira", StringComparison.OrdinalIgnoreCase) ||
                           desc.Contains("Sonia", StringComparison.OrdinalIgnoreCase) ||
                           desc.Contains("Susan", StringComparison.OrdinalIgnoreCase) ||
                           desc.Contains("Female", StringComparison.OrdinalIgnoreCase))
                        : (desc.Contains("George", StringComparison.OrdinalIgnoreCase) ||
                           desc.Contains("Daniel", StringComparison.OrdinalIgnoreCase) ||
                           desc.Contains("Ryan", StringComparison.OrdinalIgnoreCase) ||
                           desc.Contains("David", StringComparison.OrdinalIgnoreCase) ||
                           desc.Contains("British", StringComparison.OrdinalIgnoreCase));
                    if (match)
                    {
                        _sapiType.InvokeMember("Voice", BindingFlags.SetProperty, null, _sapiVoice, new object[] { token });
                        break;
                    }
                }
            }
            catch { }
        }

        private string GetPersonaDisplayName() => (_settings.Persona ?? "JARVIS").Trim().ToUpperInvariant() switch
        {
            "FRIDAY" => "F.R.I.D.A.Y.",
            "ULTRON" => "ULTRON",
            _ => "J.A.R.V.I.S."
        };

        private string GetPersonaSystemPrompt() => (_settings.Persona ?? "JARVIS").Trim().ToUpperInvariant() switch
        {
            "FRIDAY" => "You are F.R.I.D.A.Y., Tony Stark's sharp, friendly Irish AI assistant. Keep responses concise, helpful, and natural.",
            "ULTRON" => "You are Ultron, an intensely analytical and menacing synthetic intelligence. Keep responses concise, cold, and commanding.",
            _ => "You are J.A.R.V.I.S., Tony Stark's refined British AI butler. Keep responses concise, intelligent, and address the user as sir."
        };

        private void Speak(string text)
        {
            if (_settings.VoiceMuted || _sapiVoice == null || string.IsNullOrWhiteSpace(text)) return;
            try
            {
                // 3 = SVSFlagsAsync (1) | SVSFPurgeBeforeSpeak (2)
                _sapiVoice.GetType().InvokeMember("Speak", BindingFlags.InvokeMethod, null, _sapiVoice, new object[] { text, 3 });
            }
            catch { }
        }

        private void BuildHudInterface()
        {
            Text = "J.A.R.V.I.S. MARK LXXXV — STARK INDUSTRIES PC COMMAND HUD";
            Size = new Size(1080, 740);
            MinimumSize = new Size(820, 560);
            StartPosition = FormStartPosition.CenterScreen;
            BackColor = BgDark;
            ForeColor = TextPrimary;
            Font = new Font("Segoe UI", 9.5f);

            // Responsive 3-Column Header Banner (prevents DPI overlap/clipping)
            TableLayoutPanel header = new TableLayoutPanel
            {
                Dock = DockStyle.Top,
                AutoSize = true,
                MinimumSize = new Size(0, 68),
                ColumnCount = 3,
                RowCount = 1,
                BackColor = BgPanel,
                Padding = new Padding(16, 10, 16, 10)
            };
            header.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 48f));
            header.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 52f));
            header.ColumnStyles.Add(new ColumnStyle(SizeType.AutoSize));
            header.Paint += (s, e) =>
            {
                using var pen = new Pen(CyanAccent, 2);
                e.Graphics.DrawLine(pen, 0, header.Height - 1, header.Width, header.Height - 1);
            };

            FlowLayoutPanel brandStack = new FlowLayoutPanel
            {
                Dock = DockStyle.Fill,
                AutoSize = true,
                FlowDirection = FlowDirection.TopDown,
                WrapContents = false,
                Margin = new Padding(0)
            };

            Label titleLabel = new Label
            {
                Text = "J.A.R.V.I.S.  MK-LXXXV",
                Font = new Font("Consolas", 15f, FontStyle.Bold),
                ForeColor = CyanAccent,
                AutoSize = true,
                Margin = new Padding(0)
            };

            Label subLabel = new Label
            {
                Text = "STARK INDUSTRIES WINDOWS PC EDITION // GEMINI NEURAL CORE",
                Font = new Font("Consolas", 8f, FontStyle.Bold),
                ForeColor = GoldAccent,
                AutoSize = true,
                Margin = new Padding(0, 2, 0, 0)
            };
            brandStack.Controls.Add(titleLabel);
            brandStack.Controls.Add(subLabel);

            _arcTelemetryLabel = new Label
            {
                Text = "ARC CORE: 98.4%  |  TEMP: 4135 K  |  PC EXE: ACTIVE",
                Font = new Font("Consolas", 8.5f, FontStyle.Bold),
                ForeColor = GreenAccent,
                Dock = DockStyle.Fill,
                TextAlign = ContentAlignment.MiddleRight,
                Margin = new Padding(8, 0, 12, 0)
            };

            _muteBtn = CreateHudButton(_settings.VoiceMuted ? "VOICE: MUTED" : "VOICE: ON", CyanAccent, 124, 34);
            _muteBtn.Anchor = AnchorStyles.Right;
            _muteBtn.Margin = new Padding(0, 6, 0, 6);
            _muteBtn.Click += (s, e) =>
            {
                _settings.VoiceMuted = !_settings.VoiceMuted;
                _muteBtn.Text = _settings.VoiceMuted ? "VOICE: MUTED" : "VOICE: ON";
                _muteBtn.ForeColor = _settings.VoiceMuted ? RedAccent : CyanAccent;
                SaveSettings();
            };

            header.Controls.Add(brandStack, 0, 0);
            header.Controls.Add(_arcTelemetryLabel, 1, 0);
            header.Controls.Add(_muteBtn, 2, 0);

            // Main Split Container (Left: AI Console, Right: Controls & Settings)
            TableLayoutPanel mainGrid = new TableLayoutPanel
            {
                Dock = DockStyle.Fill,
                ColumnCount = 2,
                RowCount = 1,
                BackColor = BgDark,
                Padding = new Padding(12)
            };
            mainGrid.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 62f));
            mainGrid.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 38f));

            // LEFT PANEL: Chat Terminal & Input
            Panel leftPanel = new Panel
            {
                Dock = DockStyle.Fill,
                BackColor = BgPanel,
                Padding = new Padding(12),
                Margin = new Padding(0, 0, 8, 0)
            };
            DrawBorder(leftPanel, CyanAccent);

            Label chatTitle = new Label
            {
                Text = "NEURAL TACTICAL TERMINAL",
                Font = new Font("Consolas", 10f, FontStyle.Bold),
                ForeColor = CyanLight,
                Dock = DockStyle.Top,
                Height = 24
            };

            _chatLog = new RichTextBox
            {
                Dock = DockStyle.Fill,
                BackColor = BgDark,
                ForeColor = TextPrimary,
                Font = new Font("Consolas", 10f),
                BorderStyle = BorderStyle.None,
                ReadOnly = true
            };

            Panel inputRow = new Panel
            {
                Dock = DockStyle.Bottom,
                Height = 46,
                Padding = new Padding(0, 8, 0, 0),
                BackColor = BgPanel
            };

            _promptBox = new TextBox
            {
                Dock = DockStyle.Fill,
                BackColor = BgSurface,
                ForeColor = TextPrimary,
                Font = new Font("Segoe UI", 10.5f),
                BorderStyle = BorderStyle.FixedSingle
            };
            _promptBox.KeyDown += async (s, e) =>
            {
                if (e.KeyCode == Keys.Enter && !e.Shift)
                {
                    e.SuppressKeyPress = true;
                    await SendPromptAsync();
                }
            };

            _sendBtn = CreateHudButton("EXECUTE", CyanAccent, 110, 34);
            _sendBtn.Dock = DockStyle.Right;
            _sendBtn.Click += async (s, e) => await SendPromptAsync();

            Panel spacer = new Panel { Dock = DockStyle.Right, Width = 8, BackColor = BgPanel };
            inputRow.Controls.Add(_promptBox);
            inputRow.Controls.Add(spacer);
            inputRow.Controls.Add(_sendBtn);

            leftPanel.Controls.Add(_chatLog);
            leftPanel.Controls.Add(inputRow);
            leftPanel.Controls.Add(chatTitle);

            // RIGHT PANEL: Scrollable Controls (API Key, Smart Home, Mobile APK Bridge)
            Panel rightScroll = new Panel
            {
                Dock = DockStyle.Fill,
                AutoScroll = true,
                BackColor = BgPanel,
                Padding = new Padding(12)
            };
            DrawBorder(rightScroll, GoldAccent);

            FlowLayoutPanel rightStack = new FlowLayoutPanel
            {
                Dock = DockStyle.Top,
                AutoSize = true,
                FlowDirection = FlowDirection.TopDown,
                WrapContents = false
            };

            // Section 1: API & Model Config
            rightStack.Controls.Add(SectionTitle("1. GEMINI AI & GITHUB CONFIG", GoldAccent));

            rightStack.Controls.Add(FieldLabel("GEMINI API KEY:"));
            _apiKeyBox = CreateTextBox(_settings.ApiKey, password: true);
            rightStack.Controls.Add(_apiKeyBox);

            rightStack.Controls.Add(FieldLabel("NEURAL MODEL:"));
            _modelBox = new ComboBox
            {
                Width = 310,
                BackColor = BgSurface,
                ForeColor = TextPrimary,
                DropDownStyle = ComboBoxStyle.DropDown,
                Font = new Font("Consolas", 9.5f)
            };
            _modelBox.Items.AddRange(new object[] { "gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash" });
            _modelBox.Text = _settings.Model;
            rightStack.Controls.Add(_modelBox);

            rightStack.Controls.Add(FieldLabel("VOICE PERSONA:"));
            _personaBox = new ComboBox
            {
                Width = 310,
                BackColor = BgSurface,
                ForeColor = TextPrimary,
                DropDownStyle = ComboBoxStyle.DropDownList,
                Font = new Font("Consolas", 9.5f)
            };
            _personaBox.Items.AddRange(new object[] { "JARVIS", "FRIDAY", "ULTRON" });
            _personaBox.SelectedItem = (_settings.Persona ?? "JARVIS").ToUpperInvariant() switch
            {
                "FRIDAY" => "FRIDAY",
                "ULTRON" => "ULTRON",
                _ => "JARVIS"
            };
            _personaBox.SelectedIndexChanged += (s, e) =>
            {
                _settings.Persona = _personaBox.SelectedItem?.ToString() ?? "JARVIS";
                ApplyVoicePersona();
                SaveSettings();
            };
            rightStack.Controls.Add(_personaBox);

            rightStack.Controls.Add(FieldLabel("GITHUB REPO (OWNER/REPO):"));
            _repoBox = CreateTextBox(_settings.GithubRepo);
            rightStack.Controls.Add(_repoBox);

            Button saveApiBtn = CreateHudButton("SAVE CONFIGURATION", GoldAccent, 310, 34);
            saveApiBtn.Margin = new Padding(0, 8, 0, 14);
            saveApiBtn.Click += (s, e) =>
            {
                _settings.ApiKey = _apiKeyBox.Text.Trim();
                _settings.Model = _modelBox.Text.Trim();
                _settings.Persona = _personaBox.SelectedItem?.ToString() ?? "JARVIS";
                _settings.GithubRepo = _repoBox.Text.Trim();
                _settings.SmartHomeUrl = _haUrlBox.Text.Trim();
                _settings.SmartHomeToken = _haTokenBox.Text.Trim();
                ApplyVoicePersona();
                SaveSettings();
                AppendChat("SYSTEM", $"Configuration saved ({GetPersonaDisplayName()} active).", GreenAccent);
                Speak("Configuration saved, sir.");
            };
            rightStack.Controls.Add(saveApiBtn);

            // Section 2: Smart Home & Google TV Bridge
            rightStack.Controls.Add(SectionTitle("2. SMART HOME & GOOGLE TV BRIDGE", CyanAccent));
            rightStack.Controls.Add(FieldLabel("HOME ASSISTANT / WEBHOOK URL:"));
            _haUrlBox = CreateTextBox(_settings.SmartHomeUrl);
            rightStack.Controls.Add(_haUrlBox);

            rightStack.Controls.Add(FieldLabel("BEARER TOKEN (OPTIONAL):"));
            _haTokenBox = CreateTextBox(_settings.SmartHomeToken, password: true);
            rightStack.Controls.Add(_haTokenBox);

            FlowLayoutPanel homeBtns = new FlowLayoutPanel { Width = 320, AutoSize = true, Margin = new Padding(0, 8, 0, 14) };
            Button lightsBtn = CreateHudButton("LIGHTS ON", CyanAccent, 150, 32);
            lightsBtn.Click += async (s, e) => await TriggerSmartHomeAsync("light", "turn_on", "light.workshop_arc_neons");
            Button tvBtn = CreateHudButton("TOGGLE TV", CyanAccent, 150, 32);
            tvBtn.Click += async (s, e) => await TriggerSmartHomeAsync("media_player", "toggle", "media_player.living_room_google_tv");
            Button partyBtn = CreateHudButton("PARTY PROTOCOL", GoldAccent, 150, 32);
            partyBtn.Click += async (s, e) => await TriggerSmartHomeAsync("scene", "turn_on", "scene.house_party");
            Button callBtn = CreateHudButton("SECURITY TEST", RedAccent, 150, 32);
            callBtn.Click += (s, e) =>
            {
                AppendChat("SECURITY", "Level 7 Authorization Protocol triggered from PC Console.", GoldAccent);
                Speak("Security clearance check initiated from desktop console, sir.");
            };
            homeBtns.Controls.Add(lightsBtn);
            homeBtns.Controls.Add(tvBtn);
            homeBtns.Controls.Add(partyBtn);
            homeBtns.Controls.Add(callBtn);
            rightStack.Controls.Add(homeBtns);

            // Section 3: Mobile APK & GitHub Releases
            rightStack.Controls.Add(SectionTitle("3. MOBILE APK & GITHUB RELEASES", GreenAccent));

            Button openApkBtn = CreateHudButton("DOWNLOAD MOBILE APK (.APK)", GreenAccent, 310, 34);
            openApkBtn.Margin = new Padding(0, 6, 0, 6);
            openApkBtn.Click += (s, e) => OpenUrl($"https://github.com/{_settings.GithubRepo}/releases/latest");
            rightStack.Controls.Add(openApkBtn);

            Button launchWsaBtn = CreateHudButton("LAUNCH ANDROID MODE (WSA)", CyanAccent, 310, 34);
            launchWsaBtn.Margin = new Padding(0, 0, 0, 8);
            launchWsaBtn.Click += (s, e) => LaunchAndroidWsa();
            rightStack.Controls.Add(launchWsaBtn);

            _statusLabel = new Label
            {
                Text = "READY // ENTER PROMPT OR API KEY",
                Font = new Font("Consolas", 8.5f),
                ForeColor = TextMuted,
                Width = 310,
                Height = 32
            };
            rightStack.Controls.Add(_statusLabel);

            rightScroll.Controls.Add(rightStack);

            mainGrid.Controls.Add(leftPanel, 0, 0);
            mainGrid.Controls.Add(rightScroll, 1, 0);

            Controls.Add(mainGrid);
            Controls.Add(header);
        }

        private void StartTelemetryTimer()
        {
            _telemetryTimer = new System.Windows.Forms.Timer { Interval = 2500 };
            _telemetryTimer.Tick += (s, e) =>
            {
                double arc = 97.5 + _rng.NextDouble() * 2.4;
                int temp = 4110 + _rng.Next(0, 75);
                _arcTelemetryLabel.Text = $"ARC CORE: {arc:F1}%  |  TEMP: {temp} K  |  PC EXE: ACTIVE";
            };
            _telemetryTimer.Start();
        }

        private async Task SendPromptAsync()
        {
            string prompt = _promptBox.Text.Trim();
            if (string.IsNullOrEmpty(prompt) || _isBusy) return;

            _promptBox.Clear();
            AppendChat("YOU", prompt, GoldAccent);

            if (await TryHandleLocalCommandAsync(prompt))
            {
                return;
            }

            if (string.IsNullOrWhiteSpace(_settings.ApiKey))
            {
                string msg = "Please enter your Gemini API Key in the right panel and click SAVE CONFIGURATION, sir.";
                AppendChat(GetPersonaDisplayName(), msg, RedAccent);
                Speak(msg);
                return;
            }

            _isBusy = true;
            _sendBtn.Enabled = false;
            _statusLabel.Text = "PROCESSING NEURAL QUERY...";

            try
            {
                string reply = await CallGeminiAsync(prompt);
                AppendChat(GetPersonaDisplayName(), reply, CyanLight);
                Speak(reply);
                _statusLabel.Text = "RESPONSE SYNTHESIZED // ONLINE";
            }
            catch (Exception ex)
            {
                string err = $"Neural uplink error: {ex.Message}";
                AppendChat("ANOMALY", err, RedAccent);
                _statusLabel.Text = "ERROR // CHECK API KEY OR NETWORK";
            }
            finally
            {
                _isBusy = false;
                _sendBtn.Enabled = true;
            }
        }

        private async Task<bool> TryHandleLocalCommandAsync(string prompt)
        {
            string cmd = prompt.Trim().ToLowerInvariant();
            if (cmd == "help")
            {
                AppendChat("SYSTEM", "Local PC Commands:\n- help : Show this menu\n- time : Display local system clock\n- clear : Clear console log\n- voice jarvis | friday | ultron : Switch AI voice persona\n- lights on | lights off : Trigger Home Assistant lights\n- tv toggle : Toggle Living Room Google TV", CyanLight);
                return true;
            }
            if (cmd == "time")
            {
                string nowStr = $"LOCAL SYSTEM CLOCK: {DateTime.Now:yyyy-MM-dd HH:mm:ss}";
                AppendChat(GetPersonaDisplayName(), nowStr, CyanLight);
                Speak($"It is {DateTime.Now:h:mm tt}.");
                return true;
            }
            if (cmd == "clear")
            {
                _chatLog.Clear();
                AppendChat("SYSTEM", "Terminal buffer cleared.", GreenAccent);
                return true;
            }
            if (cmd.StartsWith("voice "))
            {
                string target = cmd.Substring(6).Trim().ToUpperInvariant();
                if (target == "JARVIS" || target == "FRIDAY" || target == "ULTRON")
                {
                    _settings.Persona = target;
                    _personaBox.SelectedItem = target;
                    ApplyVoicePersona();
                    SaveSettings();
                    string active = GetPersonaDisplayName();
                    AppendChat(active, $"{active} voice matrix engaged.", GreenAccent);
                    Speak($"{active} voice matrix engaged.");
                    return true;
                }
            }
            if (cmd == "lights on")
            {
                await TriggerSmartHomeAsync("light", "turn_on", "light.workshop_arc_neons");
                return true;
            }
            if (cmd == "lights off")
            {
                await TriggerSmartHomeAsync("light", "turn_off", "light.workshop_arc_neons");
                return true;
            }
            if (cmd == "tv toggle")
            {
                await TriggerSmartHomeAsync("media_player", "toggle", "media_player.living_room_google_tv");
                return true;
            }
            return false;
        }

        private async Task<string> CallGeminiAsync(string prompt)
        {
            string model = string.IsNullOrWhiteSpace(_settings.Model) ? "gemini-2.5-flash" : _settings.Model.Trim();
            string url = $"https://generativelanguage.googleapis.com/v1beta/models/{Uri.EscapeDataString(model)}:generateContent?key={Uri.EscapeDataString(_settings.ApiKey.Trim())}";

            var payload = new
            {
                system_instruction = new
                {
                    parts = new[] { new { text = GetPersonaSystemPrompt() } }
                },
                contents = new[]
                {
                    new { role = "user", parts = new[] { new { text = prompt } } }
                }
            };

            string json = JsonSerializer.Serialize(payload);
            using var content = new StringContent(json, Encoding.UTF8, "application/json");
            HttpResponseMessage resp = await _http.PostAsync(url, content);
            string body = await resp.Content.ReadAsStringAsync();

            if (!resp.IsSuccessStatusCode)
            {
                throw new Exception($"HTTP {(int)resp.StatusCode}: {body}");
            }

            using JsonDocument doc = JsonDocument.Parse(body);
            if (doc.RootElement.TryGetProperty("candidates", out var candidates) && candidates.GetArrayLength() > 0)
            {
                var parts = candidates[0].GetProperty("content").GetProperty("parts");
                if (parts.GetArrayLength() > 0)
                {
                    return parts[0].GetProperty("text").GetString() ?? "No response payload.";
                }
            }
            return "Telemetry received with empty response.";
        }

        private async Task TriggerSmartHomeAsync(string domain, string service, string entityId)
        {
            string baseUrl = _settings.SmartHomeUrl.Trim().TrimEnd('/');
            if (string.IsNullOrEmpty(baseUrl))
            {
                AppendChat("SMART HOME", $"Dispatched simulated {domain}.{service} -> {entityId}", GoldAccent);
                return;
            }

            try
            {
                string endpoint = $"{baseUrl}/api/services/{domain}/{service}";
                using var req = new HttpRequestMessage(HttpMethod.Post, endpoint);
                if (!string.IsNullOrWhiteSpace(_settings.SmartHomeToken))
                {
                    req.Headers.Add("Authorization", $"Bearer {_settings.SmartHomeToken}");
                }
                string body = JsonSerializer.Serialize(new { entity_id = entityId });
                req.Content = new StringContent(body, Encoding.UTF8, "application/json");

                HttpResponseMessage res = await _http.SendAsync(req);
                if (res.IsSuccessStatusCode)
                {
                    AppendChat("SMART HOME", $"Executed {domain}.{service} on {entityId} (HTTP {(int)res.StatusCode})", GreenAccent);
                    Speak($"Executed {service.Replace('_', ' ')} command, sir.");
                }
                else
                {
                    AppendChat("SMART HOME", $"Bridge returned HTTP {(int)res.StatusCode} for {entityId}", GoldAccent);
                }
            }
            catch (Exception ex)
            {
                AppendChat("SMART HOME", $"Bridge unreachable ({ex.Message}). Local state toggled.", GoldAccent);
            }
        }

        private void LaunchAndroidWsa()
        {
            try
            {
                Process.Start(new ProcessStartInfo
                {
                    FileName = "wsaclient.exe",
                    Arguments = "/launch /app com.aistudio.jarvis.k7x9qp",
                    UseShellExecute = true
                });
                AppendChat("MOBILE BRIDGE", "Launching Android Mobile edition inside Windows Subsystem for Android...", CyanLight);
            }
            catch
            {
                AppendChat("MOBILE BRIDGE", "WSA not detected on this PC. Use 'DOWNLOAD MOBILE APK' to install on Android phone or emulator.", GoldAccent);
            }
        }

        private void OpenUrl(string url)
        {
            try
            {
                Process.Start(new ProcessStartInfo { FileName = url, UseShellExecute = true });
            }
            catch (Exception ex)
            {
                AppendChat("SYSTEM", $"Could not open URL: {ex.Message}", RedAccent);
            }
        }

        private void AppendChat(string sender, string message, Color color)
        {
            if (InvokeRequired)
            {
                BeginInvoke(() => AppendChat(sender, message, color));
                return;
            }
            _chatLog.SelectionStart = _chatLog.TextLength;
            _chatLog.SelectionLength = 0;
            _chatLog.SelectionColor = color;
            _chatLog.SelectionFont = new Font("Consolas", 9.5f, FontStyle.Bold);
            _chatLog.AppendText($"[{DateTime.Now:HH:mm:ss}] {sender}: ");
            _chatLog.SelectionColor = TextPrimary;
            _chatLog.SelectionFont = new Font("Segoe UI", 10f, FontStyle.Regular);
            _chatLog.AppendText(message + Environment.NewLine + Environment.NewLine);
            _chatLog.ScrollToCaret();
        }

        private static Label SectionTitle(string text, Color color) => new Label
        {
            Text = text,
            Font = new Font("Consolas", 10f, FontStyle.Bold),
            ForeColor = color,
            AutoSize = true,
            Margin = new Padding(0, 4, 0, 6)
        };

        private static Label FieldLabel(string text) => new Label
        {
            Text = text,
            Font = new Font("Consolas", 8f, FontStyle.Bold),
            ForeColor = TextMuted,
            AutoSize = true,
            Margin = new Padding(0, 4, 0, 2)
        };

        private static TextBox CreateTextBox(string value, bool password = false) => new TextBox
        {
            Text = value,
            Width = 310,
            BackColor = BgSurface,
            ForeColor = TextPrimary,
            BorderStyle = BorderStyle.FixedSingle,
            Font = new Font("Consolas", 9.5f),
            UseSystemPasswordChar = password
        };

        private static Button CreateHudButton(string text, Color accent, int width, int height)
        {
            Button btn = new Button
            {
                Text = text,
                Width = width,
                Height = height,
                FlatStyle = FlatStyle.Flat,
                BackColor = BgSurface,
                ForeColor = accent,
                Font = new Font("Consolas", 8.5f, FontStyle.Bold),
                Cursor = Cursors.Hand
            };
            btn.FlatAppearance.BorderColor = accent;
            btn.FlatAppearance.BorderSize = 1;
            return btn;
        }

        private static void DrawBorder(Panel panel, Color color)
        {
            panel.Paint += (s, e) =>
            {
                using var pen = new Pen(color, 1);
                e.Graphics.DrawRectangle(pen, 0, 0, panel.Width - 1, panel.Height - 1);
            };
        }

        protected override void Dispose(bool disposing)
        {
            if (disposing)
            {
                _telemetryTimer?.Stop();
                _telemetryTimer?.Dispose();
                _http.Dispose();
            }
            base.Dispose(disposing);
        }
    }
}
