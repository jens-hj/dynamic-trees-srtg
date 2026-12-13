from PIL import Image, ImageDraw
img = Image.new("RGB", (16,16), "#122831")
draw = ImageDraw.Draw(img)
draw.ellipse((9,2,13,6),fill="#ffcc70")
draw.polygon([(0,9),(5,4),(12,11),(15,8),(15,15),(0,15)],fill="#47847a")
draw.rectangle((7,6,8,14),fill="#bd8148")
for y,w in [(9,5),(6,4),(3,2)]:
    draw.polygon([(7,y-3),(7-w,y+2),(8+w,y+2)],fill="#85c569")
    draw.line((7-w,y+2,8+w,y+2),fill="#275e42")
img.resize((128,128),Image.Resampling.NEAREST).save('src/main/resources/icon.png')
