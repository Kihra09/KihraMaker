# Loaded by KihraMaker before the game's own scripts. Generated settings: __RGSS__ = RGSS version (1, 2 or 3).
KIHRA_RGSS = __RGSS__
KIHRA_FFI = __FFI__
KIHRA_VOLUME = __VOLUME__
KIHRA_RTPS = __RTPS__

# Progress marks the app reads to tell "still loading" from "stuck" (and to explain a hang).
module KihraBoot
  def self.mark(text)
    File.open("kihra_boot.txt", "a") { |f| f.puts("#{Time.now.to_f}\t#{text}") }
  rescue StandardError
  end
end
KihraBoot.mark("shim loaded (RGSS #{KIHRA_RGSS})")

# ---- Old Ruby (1.9) methods that RPG Maker VX Ace games still use ----
begin
  class Hash
    unless method_defined?(:index)
      def index(value)
        key(value)
      end
    end
  end
  Fixnum = Integer unless defined?(Fixnum)
  Bignum = Integer unless defined?(Bignum)
rescue StandardError
end

# ---- Windows-only DLLs (steam_api, plugins) can't load here: calls become harmless no-ops ----
if KIHRA_FFI
begin
  module KihraSafeFFI
    SEEN = {}
    def self.log(lib, func, args)
      text = args.map { |a| a.is_a?(String) ? a.inspect : a.to_s }.join(", ")
      return unless func =~ /achiev|unlock|trophy/i || text =~ /achiev|unlock|trophy/i
      line = lib + "\t" + func + "\t" + text
      return if SEEN[line]
      SEEN[line] = true
      begin
        File.open("kihra_ach.log", "a") { |f| f.puts line }
      rescue StandardError
      end
    end
    def initialize(lib, func, *rest, &blk)
      super
    rescue RuntimeError, LoadError, NameError
      @kihra_missing = true
      @kihra_lib = lib.to_s
      @kihra_func = func.to_s
    end
    def call(*args)
      if @kihra_missing
        KihraSafeFFI.log(@kihra_lib, @kihra_func, args)
        return 0
      end
      super
    end
    def Call(*args)
      call(*args)
    end
  end
  MiniFFI.send(:prepend, KihraSafeFFI)
rescue StandardError
end
end

# ---- Light hook: first-frame mark, and loads the cheat code only when a command arrives ----
begin
  module KihraGraphicsHook
    def update(*args)
      r = super
      unless @kihra_first
        @kihra_first = true
        KihraBoot.mark("first frame")
      end
      @kihra_n = (@kihra_n || 0) + 1
      if @kihra_n % 8 == 0 && (@kihra_ctl || File.exist?("kihra_cmd.txt"))
        begin
          unless @kihra_ctl
            load "kihra_ctl.rb"
            @kihra_ctl = true
          end
          KihraCtl.poll
        rescue Exception
        end
      end
      r
    end
  end
  Graphics.singleton_class.prepend(KihraGraphicsHook)
rescue StandardError
end

# ---- File names are case-sensitive on Android but not on Windows: "Iconset" vs "IconSet.png" ----
# Only when a picture is not found, the real spelling is looked up (cheap, cached per folder).
begin
  module KihraCase
    EXT = %w[.png .jpg .jpeg .bmp .gif .PNG .JPG].freeze
    @dirs = {}
    @fixed = 0
    def self.entries(dir)
      @dirs[dir] ||= (Dir.entries(dir) rescue [])
    end

    # Walks the path one part at a time, ignoring case; returns the path with the real spelling.
    def self.find(name)
      parts = name.to_s.tr("\\", "/").split("/").reject { |x| x.empty? || x == "." }
      return nil if parts.empty?
      ([nil] + KIHRA_RTPS).each do |root|
        cur = root || "."
        real = []
        ok = true
        parts.each_with_index do |part, i|
          last = (i == parts.size - 1)
          list = entries(cur)
          hit = list.find { |e| e.casecmp(part) == 0 }
          hit ||= list.find { |e| File.extname(e) != "" && File.basename(e, ".*").casecmp(part) == 0 } if last
          if hit.nil?
            ok = false
            break
          end
          real << hit
          cur = File.join(cur, hit)
        end
        next unless ok
        fixed = real.join("/")
        fixed = fixed.sub(/\.[A-Za-z0-9]+\z/, "") if File.extname(fixed) != "" && File.extname(parts.last) == ""
        return fixed
      end
      nil
    end

    def self.note(name, fixed)
      @fixed += 1
      KihraBoot.mark("case fix: #{name} -> #{fixed}") if @fixed <= 20
    end

    AUDIO_EXT = %w[.ogg .mp3 .wav .mid .midi .wma .m4a].freeze

    def self.missing(name)
      @missing ||= {}
      return if @missing[name] || @missing.size > 40
      @missing[name] = true
      KihraBoot.mark("MISSING #{name}")
    end

    def initialize(*args)
      super
    rescue Errno::ENOENT
      raise unless args.size == 1 && args[0].is_a?(String)
      fixed = KihraCase.find(args[0])
      if fixed && fixed != args[0]
        KihraCase.note(args[0], fixed)
        return super(fixed)
      end
      # Still not there: a picture of the game's Graphics folder becomes an empty one so the game keeps running.
      raise unless args[0].to_s.tr("\\", "/") =~ /\A(\.\/)?graphics\//i
      KihraCase.missing(args[0])
      super(32, 32)
    end
  end

  # Sounds: fix the spelling, or stay silent instead of stopping the game.
  module KihraAudioCase
    %w[bgm_play bgs_play me_play se_play].each do |m|
      define_method(m) do |name, *rest|
        begin
          super(name, *rest)
        rescue Errno::ENOENT, IOError
          fixed = KihraCase.find(name)
          if fixed && fixed != name
            KihraCase.note(name, fixed)
            begin
              super(fixed, *rest)
            rescue Errno::ENOENT, IOError
              KihraCase.missing(name)
            end
          else
            KihraCase.missing(name)
          end
        end
      end
    end
  end
  Audio.singleton_class.prepend(KihraAudioCase) if defined?(Audio)
  Bitmap.send(:prepend, KihraCase)
rescue StandardError
end

# ---- Game volume (Settings > Advanced): applied to every sound channel ----
begin
  if KIHRA_VOLUME < 100 && defined?(Audio)
    %w[bgm bgs me se].each do |c|
      begin
        Audio.send("#{c}_volume=", KIHRA_VOLUME)
      rescue StandardError, NotImplementedError
      end
    end
  end
rescue StandardError
end
