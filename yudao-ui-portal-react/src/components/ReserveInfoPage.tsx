import { Button } from "./ui/button";
import { Card, CardContent } from "./ui/card";
import { ImageWithFallback } from "./figma/ImageWithFallback";
import {
  ArrowLeft,
  MapPin,
  Clock,
  Phone,
  Mail,
  Calendar,
  Users,
  Leaf,
  Trees,
  Award,
  Shield,
} from "lucide-react";

interface ReserveInfoPageProps {
  onBack: () => void;
}

export function ReserveInfoPage({ onBack }: ReserveInfoPageProps) {
  return (
    <div className="min-h-screen bg-background">
      {/* Header */}
      <div className="bg-white border-b sticky top-0 z-50">
        <div className="container mx-auto px-4 py-4">
          <Button variant="ghost" onClick={onBack} className="mb-2">
            <ArrowLeft className="w-4 h-4 mr-2" />
            Back to Home
          </Button>
          <h1 className="mb-2">Wilderness Biodiversity Reserve</h1>
          <p className="text-muted-foreground">
            Complete Information & Visitor Guidelines
          </p>
        </div>
      </div>

      {/* Hero Image */}
      <div className="relative h-[400px] overflow-hidden">
        <ImageWithFallback
          src="https://images.unsplash.com/photo-1649968689109-c18c862657cf?crop=entropy&cs=tinysrgb&fit=max&fm=jpg&ixid=M3w3Nzg4Nzd8MHwxfHNlYXJjaHwxfHxuYXR1cmUlMjByZXNlcnZlJTIwbGFuZHNjYXBlfGVufDF8fHx8MTc2MTYzMTg1OXww&ixlib=rb-4.1.0&q=80&w=1080&utm_source=figma&utm_medium=referral"
          alt="Nature Reserve"
          className="w-full h-full object-cover"
        />
        <div className="absolute inset-0 bg-gradient-to-t from-black/60 to-transparent" />
      </div>

      {/* Main Content */}
      <div className="container mx-auto px-4 py-12">
        {/* Quick Info Cards */}
        <div className="grid md:grid-cols-3 gap-6 -mt-20 relative z-10 mb-12">
          <Card className="bg-white shadow-lg">
            <CardContent className="pt-6">
              <div className="flex items-center gap-3 mb-2">
                <div className="p-2 rounded-lg bg-green-100">
                  <Clock className="w-5 h-5 text-green-600" />
                </div>
                <h3>Opening Hours</h3>
              </div>
              <p className="text-muted-foreground">
                Daily: 8:00 AM - 6:00 PM
                <br />
                Last entry: 5:00 PM
              </p>
            </CardContent>
          </Card>

          <Card className="bg-white shadow-lg">
            <CardContent className="pt-6">
              <div className="flex items-center gap-3 mb-2">
                <div className="p-2 rounded-lg bg-blue-100">
                  <MapPin className="w-5 h-5 text-blue-600" />
                </div>
                <h3>Location</h3>
              </div>
              <p className="text-muted-foreground">
                1234 Wilderness Road
                <br />
                Green Valley, State 12345
              </p>
            </CardContent>
          </Card>

          <Card className="bg-white shadow-lg">
            <CardContent className="pt-6">
              <div className="flex items-center gap-3 mb-2">
                <div className="p-2 rounded-lg bg-purple-100">
                  <Phone className="w-5 h-5 text-purple-600" />
                </div>
                <h3>Contact</h3>
              </div>
              <p className="text-muted-foreground">
                (555) 123-4567
                <br />
                info@wildernessreserve.org
              </p>
            </CardContent>
          </Card>
        </div>

        {/* About Section */}
        <div className="max-w-4xl mx-auto mb-16">
          <h2 className="mb-6">About the Reserve</h2>
          <div className="prose max-w-none">
            <p className="text-muted-foreground mb-4">
              Established in 1985, the Wilderness Biodiversity Reserve spans 2,500 acres
              of protected natural habitat in the heart of the Green Valley ecosystem. Our
              mission is to preserve native biodiversity, conduct scientific research, and
              provide educational opportunities for visitors of all ages.
            </p>
            <p className="text-muted-foreground mb-4">
              The reserve is home to over 450 documented species, including rare and
              endangered wildlife. Our dedicated team of scientists, rangers, and
              volunteers work year-round to monitor populations, restore habitats, and
              ensure the long-term survival of this precious ecosystem.
            </p>
            <p className="text-muted-foreground">
              We welcome over 15,000 visitors annually, offering guided tours, educational
              programs, and volunteer opportunities. Whether you're a nature enthusiast, a
              researcher, or simply looking for a peaceful escape, the Wilderness
              Biodiversity Reserve offers something for everyone.
            </p>
          </div>
        </div>

        {/* Key Features */}
        <div className="mb-16">
          <h2 className="mb-8 text-center">Reserve Highlights</h2>
          <div className="grid md:grid-cols-2 lg:grid-cols-4 gap-6">
            <div className="text-center">
              <div className="w-16 h-16 rounded-full bg-green-100 flex items-center justify-center mx-auto mb-4">
                <Leaf className="w-8 h-8 text-green-600" />
              </div>
              <h3 className="mb-2">450+ Species</h3>
              <p className="text-muted-foreground">
                Diverse flora and fauna documented and protected
              </p>
            </div>

            <div className="text-center">
              <div className="w-16 h-16 rounded-full bg-blue-100 flex items-center justify-center mx-auto mb-4">
                <Trees className="w-8 h-8 text-blue-600" />
              </div>
              <h3 className="mb-2">2,500 Acres</h3>
              <p className="text-muted-foreground">
                Of pristine wilderness and protected habitats
              </p>
            </div>

            <div className="text-center">
              <div className="w-16 h-16 rounded-full bg-purple-100 flex items-center justify-center mx-auto mb-4">
                <Award className="w-8 h-8 text-purple-600" />
              </div>
              <h3 className="mb-2">Award Winning</h3>
              <p className="text-muted-foreground">
                Recognized for excellence in conservation
              </p>
            </div>

            <div className="text-center">
              <div className="w-16 h-16 rounded-full bg-amber-100 flex items-center justify-center mx-auto mb-4">
                <Shield className="w-8 h-8 text-amber-600" />
              </div>
              <h3 className="mb-2">Protected Status</h3>
              <p className="text-muted-foreground">
                Legally protected conservation area since 1985
              </p>
            </div>
          </div>
        </div>

        {/* Visitor Information */}
        <div className="max-w-4xl mx-auto mb-16">
          <h2 className="mb-6">Visitor Information</h2>
          <div className="grid md:grid-cols-2 gap-8">
            <div>
              <h3 className="mb-4">Admission Fees</h3>
              <ul className="space-y-2 text-muted-foreground">
                <li>• Adults: $15</li>
                <li>• Children (5-12): $8</li>
                <li>• Seniors (65+): $10</li>
                <li>• Children under 5: Free</li>
                <li>• Annual Pass: $100</li>
              </ul>
            </div>

            <div>
              <h3 className="mb-4">Facilities</h3>
              <ul className="space-y-2 text-muted-foreground">
                <li>• Visitor Center with exhibits</li>
                <li>• Gift shop and café</li>
                <li>• Picnic areas</li>
                <li>• Restroom facilities</li>
                <li>• Accessible trails</li>
              </ul>
            </div>

            <div>
              <h3 className="mb-4">Activities</h3>
              <ul className="space-y-2 text-muted-foreground">
                <li>• Guided nature walks (daily at 10 AM & 2 PM)</li>
                <li>• Bird watching tours</li>
                <li>• Photography workshops</li>
                <li>• Educational programs</li>
                <li>• Research opportunities</li>
              </ul>
            </div>

            <div>
              <h3 className="mb-4">Reserve Rules</h3>
              <ul className="space-y-2 text-muted-foreground">
                <li>• Stay on marked trails</li>
                <li>• No pets allowed (except service animals)</li>
                <li>• No feeding wildlife</li>
                <li>• Take only photos, leave only footprints</li>
                <li>• Quiet observation encouraged</li>
              </ul>
            </div>
          </div>
        </div>

        {/* Getting Here */}
        <div className="max-w-4xl mx-auto mb-16">
          <h2 className="mb-6">Getting Here</h2>
          <Card>
            <CardContent className="pt-6">
              <div className="grid md:grid-cols-2 gap-6">
                <div>
                  <h3 className="mb-3">By Car</h3>
                  <p className="text-muted-foreground mb-4">
                    From downtown: Take Highway 101 North for 25 miles, exit at
                    Wilderness Road. Follow signs for 5 miles to reserve entrance.
                    Free parking available.
                  </p>
                  <h3 className="mb-3">By Public Transit</h3>
                  <p className="text-muted-foreground">
                    Take bus route 45 from Central Station. Departs hourly on weekends,
                    every 30 minutes on weekdays. Journey time approximately 45 minutes.
                  </p>
                </div>
                <div className="bg-gray-100 rounded-lg flex items-center justify-center p-8">
                  <div className="text-center">
                    <MapPin className="w-12 h-12 text-green-600 mx-auto mb-2" />
                    <p className="text-muted-foreground">Interactive map coming soon</p>
                  </div>
                </div>
              </div>
            </CardContent>
          </Card>
        </div>

        {/* Contact Section */}
        <div className="max-w-4xl mx-auto">
          <Card className="bg-green-50 border-green-200">
            <CardContent className="pt-6">
              <div className="text-center">
                <h3 className="mb-4">Have Questions?</h3>
                <p className="text-muted-foreground mb-6">
                  Our team is here to help plan your visit and answer any questions.
                </p>
                <div className="flex gap-4 justify-center flex-wrap">
                  <Button className="bg-green-600 hover:bg-green-700">
                    <Mail className="w-4 h-4 mr-2" />
                    Email Us
                  </Button>
                  <Button variant="outline">
                    <Phone className="w-4 h-4 mr-2" />
                    Call Us
                  </Button>
                  <Button variant="outline">
                    <Calendar className="w-4 h-4 mr-2" />
                    Book a Tour
                  </Button>
                </div>
              </div>
            </CardContent>
          </Card>
        </div>
      </div>
    </div>
  );
}
