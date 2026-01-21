# copycode
Simple tool to agregate all code from certain path into clipboard, to easier LLM prompting (works on fedora and MacOs)

### 1. Build the Project
Open your terminal in the repository folder and run:

```bash
mvn clean package
```
### 2. Install to system
Open your terminal in the repository folder and run:

```bash
mkdir -p ~/.local/lib/copycode

cp target/copycode-1.0-SNAPSHOT.jar ~/.local/lib/copycode/copycode.jar

mkdir -p ~/.local/bin
cat > ~/.local/bin/copycode << 'EOF'
#!/bin/bash
java -jar "$HOME/.local/lib/copycode/copycode.jar" "$@"
EOF

chmod +x ~/.local/bin/copycode
```
### 3. Usage
Navigate to any project and run
```bash
copycode .
```
### 4. Troubleshooting
#### command not found
for bash:
```bash
echo 'export PATH="$HOME/.local/bin:$PATH"' >> ~/.bashrc
source ~/.bashrc
```
for zsh (mac)
```bash
echo 'export PATH="$HOME/.local/bin:$PATH"' >> ~/.zshrc
source ~/.zshrc
```



