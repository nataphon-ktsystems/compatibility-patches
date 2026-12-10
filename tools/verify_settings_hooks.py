"""Regression check for Activity parameter-register reuse (requires androguard)."""
import argparse
from zipfile import ZipFile
from androguard.core.dex import DEX
from loguru import logger
logger.remove()
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('apk')
args = parser.parse_args()
targets = {
    'Lcom/azarlive/android/presentation/main/MainActivity;': 'initialize',
    'Lcom/azarlive/android/presentation/more/accountsettings/AccountSettingsActivity;': 'install',
}
found = set()
with ZipFile(args.apk) as archive:
    for name in reversed(archive.namelist()):
        if not (name.startswith('classes') and name.endswith('.dex')):
            continue
        for method in DEX(archive.read(name)).get_encoded_methods():
            owner = method.get_class_name()
            if owner not in targets or method.get_name() != 'onCreate':
                continue
            instructions = list(method.get_instructions())
            hook = 'ClientFilterSettings;->' + targets[owner]
            matches = [i for i, ins in enumerate(instructions) if hook in ins.get_output()]
            expected = 0 if targets[owner] == 'initialize' else 1
            assert matches == [expected], (owner, matches)
            if expected == 1:
                assert instructions[0].get_name() == 'invoke-super'
            assert instructions[expected].get_name() == 'invoke-static/range'
            found.add(owner)
        if found == set(targets):
            break
assert found == set(targets), found
print('PASS: settings hooks precede Activity register reuse; account hook follows super')
